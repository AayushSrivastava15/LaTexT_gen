package com.app.conversion.controller;

import com.app.conversion.model.ConversionJob;
import com.app.conversion.model.ConversionStatus;
import com.app.conversion.service.ConversionJobService;
import com.app.security.SecurityAuditService;
import com.app.security.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/conversions")
public class ConversionController {

    private final ConversionJobService conversionJobService;
    private final SecurityAuditService auditService;

    public ConversionController(ConversionJobService conversionJobService, SecurityAuditService auditService) {
        this.conversionJobService = conversionJobService;
        this.auditService = auditService;
    }

    @PostMapping("/pdf/{uploadId}")
    public ResponseEntity<Map<String, Object>> createConversionJob(@PathVariable String uploadId) {
        String ownerId = SecurityUtils.getCurrentUserId();
        ConversionJob job = conversionJobService.createJob(uploadId, ownerId);
        conversionJobService.startConversion(job.getId());

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
            "conversionId", job.getId(),
            "status", job.getStatus().name()
        ));
    }

    @GetMapping("/{conversionId}")
    public ResponseEntity<Map<String, Object>> getConversionStatus(@PathVariable String conversionId) {
        String ownerId = SecurityUtils.getCurrentUserId();
        ConversionJob job = conversionJobService.getJobForOwner(conversionId, ownerId).orElse(null);
        if (job == null) {
            auditService.logEvent(ownerId, "CONVERSION_ACCESS_DENIED", conversionId, "NOT_FOUND_OR_FORBIDDEN");
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("conversionId", job.getId());
        response.put("status", job.getStatus().name());

        if (job.getStatus() == ConversionStatus.COMPLETED) {
            response.put("documentId", job.getDocumentId());
            response.put("confidence", job.getConfidence() != null ? job.getConfidence() : 0.88);
            response.put("warnings", job.getWarnings());
            response.put("progress", 100);
            response.put("stage", "Completed");
        } else if (job.getStatus() == ConversionStatus.FAILED) {
            response.put("errorCode", job.getErrorCode());
            response.put("message", job.getErrorMessage());
            response.put("progress", job.getProgress());
            response.put("stage", job.getStage());
        } else {
            response.put("progress", job.getProgress());
            response.put("stage", job.getStage());
        }

        return ResponseEntity.ok(response);
    }
}
