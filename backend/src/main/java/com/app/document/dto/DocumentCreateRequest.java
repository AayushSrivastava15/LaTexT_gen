package com.app.document.dto;

import jakarta.validation.constraints.Size;

public record DocumentCreateRequest(
    @Size(max = 255, message = "Title must not exceed 255 characters")
    String title,
    String templateId,
    String documentClass
) {}
