package com.app.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cryptographically verifies Firebase ID Tokens (RS256) against Google's official
 * SecureToken X.509 public certificates when Firebase Admin SDK credentials are
 * not yet loaded. Validates signature, alg, kid, iss, aud, exp, iat, and sub.
 */
@Component
public class FirebasePublicKeyJwtVerifier {

    private static final Logger log = LoggerFactory.getLogger(FirebasePublicKeyJwtVerifier.class);
    private static final String CERTS_URL =
            "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
    private static final Pattern MAX_AGE_PATTERN = Pattern.compile("max-age=(\\d+)");
    private static final long CLOCK_SKEW_SECONDS = 300L;

    private final ObjectMapper objectMapper;
    private final String projectId;
    private final String expectedIssuer;
    private final HttpClient httpClient;

    private volatile long cacheExpiresAtEpochSec = 0L;
    private final ConcurrentHashMap<String, PublicKey> keyCache = new ConcurrentHashMap<>();

    public FirebasePublicKeyJwtVerifier(
            ObjectMapper objectMapper,
            @Value("${app.firebase.project-id:reverse-overleaf-2026a}") String projectId
    ) {
        this.objectMapper = objectMapper;
        this.projectId = projectId;
        this.expectedIssuer = "https://securetoken.google.com/" + projectId;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public AuthenticatedUser verify(String jwt) {
        if (jwt == null || jwt.isBlank()) {
            throw new SecurityException("Empty JWT");
        }
        String[] parts = jwt.split("\\.");
        if (parts.length != 3) {
            throw new SecurityException("Malformed JWT structure");
        }

        try {
            Base64.Decoder urlDecoder = Base64.getUrlDecoder();
            byte[] headerBytes = urlDecoder.decode(parts[0]);
            byte[] payloadBytes = urlDecoder.decode(parts[1]);
            byte[] signatureBytes = urlDecoder.decode(parts[2]);

            JsonNode header = objectMapper.readTree(headerBytes);
            String alg = textOrNull(header, "alg");
            String kid = textOrNull(header, "kid");
            if (!"RS256".equals(alg)) {
                throw new SecurityException("Unsupported JWT algorithm: " + alg);
            }
            if (kid == null || kid.isBlank()) {
                throw new SecurityException("Missing JWT key ID (kid)");
            }

            PublicKey publicKey = resolvePublicKey(kid);
            if (publicKey == null) {
                throw new SecurityException("Unknown Firebase signing key ID");
            }

            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(publicKey);
            byte[] signedData = (parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII);
            verifier.update(signedData);
            if (!verifier.verify(signatureBytes)) {
                throw new SecurityException("Invalid JWT RS256 signature");
            }

            JsonNode payload = objectMapper.readTree(payloadBytes);
            String aud = textOrNull(payload, "aud");
            String iss = textOrNull(payload, "iss");
            String sub = textOrNull(payload, "sub");
            long exp = payload.has("exp") ? payload.get("exp").asLong(0L) : 0L;
            long iat = payload.has("iat") ? payload.get("iat").asLong(0L) : 0L;
            long now = Instant.now().getEpochSecond();

            if (!projectId.equals(aud)) {
                throw new SecurityException("Invalid JWT audience");
            }
            if (!expectedIssuer.equals(iss)) {
                throw new SecurityException("Invalid JWT issuer");
            }
            if (sub == null || sub.isBlank() || sub.length() > 128) {
                throw new SecurityException("Invalid JWT subject (uid)");
            }
            if (exp <= now - CLOCK_SKEW_SECONDS) {
                throw new SecurityException("JWT has expired");
            }
            if (iat > now + CLOCK_SKEW_SECONDS) {
                throw new SecurityException("JWT issued-at timestamp is in the future");
            }

            String email = textOrNull(payload, "email");
            boolean emailVerified = payload.has("email_verified") && payload.get("email_verified").asBoolean(false);
            return new AuthenticatedUser(sub, email, emailVerified);
        } catch (SecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new SecurityException("Failed to verify Firebase ID token", e);
        }
    }

    private PublicKey resolvePublicKey(String kid) throws Exception {
        long now = Instant.now().getEpochSecond();
        PublicKey cached = keyCache.get(kid);
        if (cached != null && now < cacheExpiresAtEpochSec) {
            return cached;
        }
        refreshKeys();
        return keyCache.get(kid);
    }

    private synchronized void refreshKeys() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(CERTS_URL))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) {
            throw new SecurityException("Failed to fetch Firebase public certificates (HTTP " + resp.statusCode() + ")");
        }

        Map<String, String> certs = objectMapper.readValue(resp.body(), new TypeReference<>() {});
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        ConcurrentHashMap<String, PublicKey> nextKeys = new ConcurrentHashMap<>();
        for (Map.Entry<String, String> entry : certs.entrySet()) {
            try (ByteArrayInputStream in = new ByteArrayInputStream(entry.getValue().getBytes(StandardCharsets.UTF_8))) {
                X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
                nextKeys.put(entry.getKey(), cert.getPublicKey());
            }
        }

        long maxAge = 3600L;
        String cacheControl = resp.headers().firstValue("Cache-Control").orElse("");
        Matcher m = MAX_AGE_PATTERN.matcher(cacheControl);
        if (m.find()) {
            maxAge = Math.max(60L, Long.parseLong(m.group(1)));
        }

        keyCache.clear();
        keyCache.putAll(nextKeys);
        cacheExpiresAtEpochSec = Instant.now().getEpochSecond() + maxAge;
        log.info("Refreshed {} Firebase X.509 public signing certificates (TTL {}s)", keyCache.size(), maxAge);
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return null;
        }
        return node.get(field).asText();
    }
}
