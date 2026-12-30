package com.app.conversion.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ConversionJob {
    private String id;
    private String ownerId;
    private String uploadId;
    private String documentId;
    private ConversionStatus status;
    private int progress;
    private String stage;
    private Double confidence;
    private List<String> warnings = new ArrayList<>();
    private String errorCode;
    private String errorMessage;
    private String originalFilename;
    private String storagePath;
    private Instant createdAt;
    private Instant completedAt;

    public ConversionJob() {
        this.createdAt = Instant.now();
        this.status = ConversionStatus.QUEUED;
        this.progress = 0;
        this.stage = "Queued";
    }

    public ConversionJob(String id, String uploadId, String originalFilename, String storagePath) {
        this();
        this.id = id;
        this.uploadId = uploadId;
        this.originalFilename = originalFilename;
        this.storagePath = storagePath;
    }

    public ConversionJob(String id, String ownerId, String uploadId, String originalFilename, String storagePath) {
        this(id, uploadId, originalFilename, storagePath);
        this.ownerId = ownerId;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public String getUploadId() { return uploadId; }
    public void setUploadId(String uploadId) { this.uploadId = uploadId; }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public ConversionStatus getStatus() { return status; }
    public void setStatus(ConversionStatus status) { this.status = status; }

    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }

    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }

    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
