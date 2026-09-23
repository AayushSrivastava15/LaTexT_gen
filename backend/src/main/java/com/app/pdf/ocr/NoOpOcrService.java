package com.app.pdf.ocr;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnMissingBean(type = "CustomOcrService")
public class NoOpOcrService implements OcrService {

    private static final Logger log = LoggerFactory.getLogger(NoOpOcrService.class);

    @Override
    public OcrResult process(byte[] imageBytes) {
        log.debug("NoOpOcrService called. OCR provider is in standby mode.");
        return OcrResult.notProcessed("NoOpOcrService - OCR pipeline in standby for Part 3.");
    }

    @Override
    public boolean isAvailable() {
        return false;
    }
}
