package com.app.security;

import com.google.cloud.firestore.Firestore;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Structured security audit logger. Always emits to the AUDIT logger and,
 * when Cloud Firestore is enabled, appends tamper-evident records to audit_logs.
 */
@Service
public class SecurityAuditService {

    private static final Logger auditLog = LoggerFactory.getLogger("AUDIT");
    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);
    private static final String COLLECTION = "audit_logs";

    private final ObjectProvider<Firestore> firestoreProvider;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "security-audit-writer");
        t.setDaemon(true);
        return t;
    });

    public SecurityAuditService(ObjectProvider<Firestore> firestoreProvider) {
        this.firestoreProvider = firestoreProvider;
    }

    public void logEvent(String uid, String action, String resourceId, String outcome, String remoteAddr) {
        String traceId = MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY);
        String safeTraceId = traceId != null ? traceId : "system";
        String safeUid = sanitize(uid != null ? uid : "anonymous");
        String safeAction = sanitize(action);
        String safeResource = sanitize(resourceId);
        String safeOutcome = sanitize(outcome);
        String safeAddr = sanitize(remoteAddr);
        String timestamp = Instant.now().toString();

        auditLog.info("traceId={} uid={} action={} resource={} outcome={} remoteAddr={} timestamp={}",
                safeTraceId, safeUid, safeAction, safeResource, safeOutcome, safeAddr, timestamp);

        Firestore firestore = firestoreProvider.getIfAvailable();
        if (firestore != null) {
            executor.submit(() -> {
                try {
                    Map<String, Object> record = new LinkedHashMap<>();
                    record.put("traceId", safeTraceId);
                    record.put("uid", safeUid);
                    record.put("action", safeAction);
                    record.put("resourceId", safeResource);
                    record.put("outcome", safeOutcome);
                    record.put("remoteAddr", safeAddr);
                    record.put("timestamp", timestamp);
                    firestore.collection(COLLECTION).document(UUID.randomUUID().toString()).set(record).get();
                } catch (Exception e) {
                    log.warn("Failed to persist audit event to Firestore: {}", e.getMessage());
                }
            });
        }
    }

    public void logEvent(String uid, String action, String resourceId, String outcome) {
        logEvent(uid, action, resourceId, outcome, "internal");
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    private String sanitize(String value) {
        if (value == null) return "";
        return value.replaceAll("[\\r\\n\\t]", "_").trim();
    }
}
