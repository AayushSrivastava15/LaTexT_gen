package com.app.security;

import com.app.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Verifies Firebase ID Tokens (Authorization: Bearer header only).
 * - When app.firebase.enabled=true: uses FirebaseAuth.verifyIdToken(token, true) (with revocation check).
 * - When app.firebase.enabled=false: cryptographically verifies RS256 signature & claims
 *   against Google's official SecureToken X.509 public certificates.
 * Never accepts tokens in query parameters.
 */
@Component
public class FirebaseAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(FirebaseAuthenticationFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final ObjectProvider<FirebaseAuth> firebaseAuthProvider;
    private final FirebasePublicKeyJwtVerifier publicKeyJwtVerifier;
    private final SecurityAuditService auditService;
    private final ObjectMapper objectMapper;
    private final boolean firebaseEnabled;

    public FirebaseAuthenticationFilter(
            ObjectProvider<FirebaseAuth> firebaseAuthProvider,
            FirebasePublicKeyJwtVerifier publicKeyJwtVerifier,
            SecurityAuditService auditService,
            ObjectMapper objectMapper,
            @Value("${app.firebase.enabled:false}") boolean firebaseEnabled
    ) {
        this.firebaseAuthProvider = firebaseAuthProvider;
        this.publicKeyJwtVerifier = publicKeyJwtVerifier;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.firebaseEnabled = firebaseEnabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || "/api/health".equals(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (request.getParameter("token") != null || request.getParameter("idToken") != null) {
            auditService.logEvent(null, "AUTH_REJECTED_QUERY_TOKEN", request.getRequestURI(), "DENIED", request.getRemoteAddr());
            writeUnauthorized(request, response, "Tokens must be sent in the Authorization header, not in query parameters.");
            return;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            writeUnauthorized(request, response, "Empty Bearer token.");
            return;
        }

        FirebaseAuth firebaseAuth = firebaseAuthProvider.getIfAvailable();
        if (firebaseEnabled && firebaseAuth != null) {
            try {
                FirebaseToken decoded = firebaseAuth.verifyIdToken(token, true);
                setAuthentication(new AuthenticatedUser(
                        decoded.getUid(),
                        decoded.getEmail(),
                        decoded.isEmailVerified()
                ));
                filterChain.doFilter(request, response);
            } catch (FirebaseAuthException e) {
                SecurityContextHolder.clearContext();
                log.warn("Firebase token verification failed [{}]", e.getAuthErrorCode());
                auditService.logEvent(null, "AUTH_INVALID_TOKEN", request.getRequestURI(), "DENIED", request.getRemoteAddr());
                writeUnauthorized(request, response, "Invalid, expired, or revoked authentication token.");
            }
            return;
        }

        // Public-key RS256 verification when Admin SDK service account is not yet configured
        try {
            AuthenticatedUser principal = publicKeyJwtVerifier.verify(token);
            setAuthentication(principal);
            filterChain.doFilter(request, response);
        } catch (SecurityException e) {
            SecurityContextHolder.clearContext();
            log.warn("Firebase public-key JWT verification failed: {}", e.getMessage());
            auditService.logEvent(null, "AUTH_INVALID_TOKEN", request.getRequestURI(), "DENIED", request.getRemoteAddr());
            writeUnauthorized(request, response, "Invalid or expired authentication token.");
        }
    }

    private void setAuthentication(AuthenticatedUser principal) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response, String message) throws IOException {
        String traceId = String.valueOf(request.getAttribute(TraceIdFilter.TRACE_ID_MDC_KEY));
        ErrorResponse body = ErrorResponse.of(
                HttpStatus.UNAUTHORIZED.value(),
                "UNAUTHORIZED",
                message,
                request.getRequestURI(),
                traceId
        );
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
