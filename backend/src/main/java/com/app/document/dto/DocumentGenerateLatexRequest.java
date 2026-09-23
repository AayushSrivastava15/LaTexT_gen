package com.app.document.dto;

import com.app.document.model.CanonicalDocument;

public record DocumentGenerateLatexRequest(
    CanonicalDocument document
) {}
