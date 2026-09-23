package com.app.document.dto;

public record DocumentSummaryDto(
    String id,
    String title,
    String type,
    String templateId,
    String status,
    String updatedAt,
    String createdAt,
    boolean favorite
) {}
