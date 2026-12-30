package com.app.document.dto;

import com.app.document.model.DocumentBlock;
import com.app.document.model.DocumentMetadata;
import com.app.document.model.DocumentSettings;
import jakarta.validation.constraints.Size;

import java.util.List;

public record DocumentUpdateRequest(
    @Size(max = 255, message = "Title must not exceed 255 characters")
    String title,
    DocumentMetadata metadata,
    DocumentSettings settings,
    @Size(max = 500, message = "Document cannot exceed 500 blocks")
    List<DocumentBlock> blocks
) {}
