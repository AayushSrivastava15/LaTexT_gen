package com.app.document.dto;

import java.util.List;

public record GenerateLatexResponse(
    String documentId,
    String latexSource,
    String generatedAt,
    List<String> warnings
) {
    public static GenerateLatexResponse of(String documentId, String latexSource) {
        return new GenerateLatexResponse(documentId, latexSource, java.time.Instant.now().toString(), List.of());
    }
}
