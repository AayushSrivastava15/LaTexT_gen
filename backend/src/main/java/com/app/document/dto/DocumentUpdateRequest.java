package com.app.document.dto;

import com.app.document.model.DocumentBlock;
import com.app.document.model.DocumentMetadata;
import com.app.document.model.DocumentSettings;

import java.util.List;

public record DocumentUpdateRequest(
    String title,
    DocumentMetadata metadata,
    DocumentSettings settings,
    List<DocumentBlock> blocks
) {}
