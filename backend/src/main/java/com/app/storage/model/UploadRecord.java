package com.app.storage.model;

import java.time.Instant;

public record UploadRecord(
    String uploadId,
    String originalFilename,
    String storagePath,
    long sizeBytes,
    String mimeType,
    Instant createdAt
) {}
