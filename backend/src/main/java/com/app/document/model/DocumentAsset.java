package com.app.document.model;

public record DocumentAsset(
    String id,
    String fileName,
    String url,
    Long fileSizeBytes,
    String mimeType
) {}
