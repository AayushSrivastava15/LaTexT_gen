package com.app.security;

import com.app.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sliding fixed-window rate limiter keyed by authenticated UID or client IP.
 * Applies stricter limits to resource-intensive upload and compilation routes.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;

    private final ObjectMapper objectMapper;
    private final int generalLimitPerMinute;
    private final int heavyLimitPerMinute;
    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(
            ObjectMapper objectMapper,
            @Value("${app.security.rate-limit-per-minute:120}") int generalLimitPerMinute,
            @Value("${app.security.heavy-rate-limit-per-minute:20}") int heavyLimitPerMinute
    ) {
        this.objectMapper = objectMapper;
        this.generalLimitPerMinute = Math.max(10, generalLimitPerMinute);
        this.heavyLimitPerMinute = Math.max(5, heavyLimitPerMinute);
    }

    private static class WindowCounter {
        volatile long windowStartMs;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowStartMs) {
            this.windowStartMs = windowStartMs;
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || "/api/health".equals(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean isHeavy = path.startsWith("/api/uploads")
                || path.endsWith("/compile")
                || path.startsWith("/api/conversions/pdf/");

        int limit = isHeavy ? heavyLimitPerMinute : generalLimitPerMinute;
        String bucket = (isHeavy ? "heavy:" : "general:") + resolveClientKey(request);

        long now = Instant.now().toEpochMilli();
        WindowCounter counter = counters.compute(bucket, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
                return new WindowCounter(now);
            }
            return existing;
        });

        int current = counter.count.incrementAndGet();
        if (current > limit) {
            String traceId = String.valueOf(request.getAttribute(TraceIdFilter.TRACE_ID_MDC_KEY));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ErrorResponse error = ErrorResponse.of(
                    HttpStatus.TOO_MANY_REQUESTS.value(),
                    "RATE_LIMIT_EXCEEDED",
                    "Too many requests. Please retry after 60 seconds.",
                    path,
                    traceId
            );
            objectMapper.writeValue(response.getWriter(), error);
            return;
        }

        // Prevent unbounded map growth
        if (counters.size() > 10_000) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().windowStartMs >= WINDOW_MS * 2);
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientKey(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
            return "uid:" + auth.getName();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return "ip:" + forwarded.split(",")[0].trim();
        }
        return "ip:" + request.getRemoteAddr();
    }
}
