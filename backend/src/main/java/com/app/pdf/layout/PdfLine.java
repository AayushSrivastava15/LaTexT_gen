package com.app.pdf.layout;

import com.app.pdf.model.PdfTextElement;

import java.util.List;

public record PdfLine(
    float x,
    float y,
    float width,
    float height,
    List<PdfTextElement> elements,
    float averageFontSize,
    boolean isBold,
    boolean isItalic,
    String fullText
) {
    public float getRight() {
        return x + width;
    }

    public float getBottom() {
        return y + height;
    }
}
