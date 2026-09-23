package com.app.pdf.model;

public record PdfTextElement(
    String text,
    float x,
    float y,
    float width,
    float height,
    float fontSize,
    String fontFamily,
    boolean bold,
    boolean italic,
    String color,
    int pageNumber
) {
    public float getRight() {
        return x + width;
    }

    public float getBottom() {
        return y + height;
    }
}
