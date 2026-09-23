package com.app.pdf.model;

public record PdfImageElement(
    int pageNumber,
    float x,
    float y,
    float width,
    float height,
    String assetId,
    byte[] imageBytes,
    String mimeType
) {}
