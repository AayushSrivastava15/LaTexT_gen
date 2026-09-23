package com.app.pdf.ocr;

public interface OcrService {
    OcrResult process(byte[] imageBytes);
    boolean isAvailable();
}
