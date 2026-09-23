package com.app.pdf.model;

import java.util.List;

public record PdfPage(
    int pageNumber,
    float width,
    float height,
    List<PdfTextElement> textElements,
    List<PdfImageElement> imageElements,
    List<PdfLinkElement> linkElements
) {
    public boolean hasSelectableText() {
        return textElements != null && !textElements.isEmpty();
    }

    public int totalCharacterCount() {
        if (textElements == null) return 0;
        return textElements.stream()
            .mapToInt(e -> e.text() != null ? e.text().length() : 0)
            .sum();
    }
}
