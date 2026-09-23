package com.app.pdf.ocr;

public record OcrResult(
    boolean processed,
    String extractedText,
    double confidence,
    String provider
) {
    public static OcrResult notProcessed(String reason) {
        return new OcrResult(false, "", 0.0, reason);
    }
}
