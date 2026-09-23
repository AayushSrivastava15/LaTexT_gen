package com.app.pdf.model;

public record PdfLinkElement(
    int pageNumber,
    String text,
    String url,
    float x,
    float y,
    float width,
    float height
) {
    public boolean contains(float px, float py) {
        return px >= x && px <= (x + width) && py >= y && py <= (y + height);
    }
}
