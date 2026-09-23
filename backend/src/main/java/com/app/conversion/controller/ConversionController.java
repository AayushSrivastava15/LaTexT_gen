package com.app.conversion.controller;

import com.app.conversion.model.ConversionJob;
import com.app.conversion.model.ConversionStatus;
import com.app.conversion.service.ConversionJobService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/conversions")
public class ConversionController {

    private final ConversionJobService conversionJobService;

    public ConversionController(ConversionJobService conversionJobService) {
        this.conversionJobService = conversionJobService;
    }

    @PostMapping("/pdf/{uploadId}")
    public ResponseEntity<Map<String, Object>> createConversionJob(@PathVariable String uploadId) {
        ConversionJob job = conversionJobService.createJob(uploadId);
        // Start conversion asynchronously
        conversionJobService.startConversion(job.getId());

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
            "conversionId", job.getId(),
            "status", job.getStatus().name()
        ));
    }

    @GetMapping("/{conversionId}")
    public ResponseEntity<Map<String, Object>> getConversionStatus(@PathVariable String conversionId) {
        ConversionJob job = conversionJobService.getJob(conversionId).orElse(null);
        if (job == null) {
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
