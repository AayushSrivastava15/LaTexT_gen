package com.app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getHealth() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "timestamp", Instant.now().toString(),
            "version", "1.0.0-SNAPSHOT",
            "services", Map.of(
                "storage", "READY",
                "latexGenerator", "READY",
                "compiler", "STUB_ACTIVE",
                "cloudIntegration", "PREPARED"
            )
        ));
    }
}
