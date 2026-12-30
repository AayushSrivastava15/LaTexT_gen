package com.app.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Application-layer AES-256-GCM encryption at rest for document AST payloads
 * and chunked PDF blobs stored in Cloud Firestore.
 */
@Service
public class PayloadEncryptionService {

    private static final Logger log = LoggerFactory.getLogger(PayloadEncryptionService.class);
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String ENVELOPE_PREFIX = "v1:";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int KEY_LENGTH_BYTES = 32;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public PayloadEncryptionService(
            @Value("${app.security.encryption-key:}") String base64Key,
            @Value("${app.firebase.enabled:false}") boolean firebaseEnabled
    ) {
        if (base64Key == null || base64Key.isBlank()) {
            if (firebaseEnabled) {
                throw new IllegalStateException(
                        "APP_ENCRYPTION_KEY must be configured as a 32-byte Base64 string when FIREBASE_ENABLED=true"
                );
            }
            byte[] ephemeralKey = new byte[KEY_LENGTH_BYTES];
            secureRandom.nextBytes(ephemeralKey);
            this.secretKey = new SecretKeySpec(ephemeralKey, "AES");
            log.warn("APP_ENCRYPTION_KEY is not set; using ephemeral AES-256-GCM key for non-Firebase mode.");
        } else {
            byte[] decoded;
            try {
                decoded = Base64.getDecoder().decode(base64Key.trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("APP_ENCRYPTION_KEY must be valid Base64", e);
            }
            if (decoded.length != KEY_LENGTH_BYTES) {
                throw new IllegalStateException(
                        "APP_ENCRYPTION_KEY must decode to exactly 32 bytes (256 bits), got " + decoded.length
                );
            }
            this.secretKey = new SecretKeySpec(decoded, "AES");
            log.info("Initialized AES-256-GCM PayloadEncryptionService with configured master key.");
        }
    }

    public String encryptText(String plaintext) {
        if (plaintext == null) {
            throw new IllegalArgumentException("Plaintext cannot be null");
        }
        byte[] cipherBytes = encryptBytes(plaintext.getBytes(StandardCharsets.UTF_8));
        return ENVELOPE_PREFIX + Base64.getEncoder().encodeToString(cipherBytes);
    }

    public String decryptText(String encryptedEnvelope) {
        if (encryptedEnvelope == null || !encryptedEnvelope.startsWith(ENVELOPE_PREFIX)) {
            throw new SecurityException("Unsupported or tampered encryption envelope");
        }
        String encoded = encryptedEnvelope.substring(ENVELOPE_PREFIX.length());
        byte[] cipherBytes;
        try {
            cipherBytes = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            throw new SecurityException("Corrupted Base64 ciphertext envelope", e);
        }
        byte[] plainBytes = decryptBytes(cipherBytes);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    public byte[] encryptBytes(byte[] plainBytes) {
        if (plainBytes == null) {
            throw new IllegalArgumentException("Plain bytes cannot be null");
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plainBytes);

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return buffer.array();
        } catch (GeneralSecurityException e) {
            throw new SecurityException("AES-256-GCM encryption failed", e);
        }
    }

    public byte[] decryptBytes(byte[] cipherBytes) {
        if (cipherBytes == null || cipherBytes.length <= IV_LENGTH_BYTES) {
            throw new SecurityException("Invalid or truncated AES-256-GCM payload");
        }
        try {
            ByteBuffer buffer = ByteBuffer.wrap(cipherBytes);
            byte[] iv = new byte[IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            return cipher.doFinal(ciphertext);
        } catch (GeneralSecurityException e) {
            throw new SecurityException("AES-256-GCM decryption or authentication tag verification failed", e);
        }
    }

    public String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public String sha256Hex(String input) {
        return sha256Hex(input.getBytes(StandardCharsets.UTF_8));
    }
}
