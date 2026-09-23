package com.app.pdf.validation;

import com.app.pdf.config.PdfProcessingProperties;
import com.app.pdf.exception.PdfValidationException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
public class PdfValidationService {

    private static final Logger log = LoggerFactory.getLogger(PdfValidationService.class);
    private final PdfProcessingProperties properties;
    private final Tika tika;

    public PdfValidationService(PdfProcessingProperties properties) {
        this.properties = properties;
        this.tika = new Tika();
    }

    public record PdfValidationResult(boolean valid, int pageCount, String mimeType, long sizeBytes) {}

    public PdfValidationResult validate(byte[] pdfBytes, String filename) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            log.warn("PDF validation failed: file is empty. Filename: {}", filename);
            throw new PdfValidationException("PDF_EMPTY", "Uploaded PDF file cannot be empty.");
        }

        // 1. File size check
        if (pdfBytes.length > properties.getMaxSizeBytes()) {
            log.warn("PDF validation failed: file size exceeds limit ({} > {} bytes)", pdfBytes.length, properties.getMaxSizeBytes());
            throw new PdfValidationException(
                "PDF_TOO_LARGE",
                String.format("PDF size (%d MB) exceeds the maximum allowed limit of %d MB.",
                    pdfBytes.length / (1024 * 1024), properties.getMaxSizeMb())
            );
        }

        // 2. Extension check
        if (filename != null && !filename.trim().toLowerCase().endsWith(".pdf")) {
            log.warn("PDF validation failed: invalid file extension: {}", filename);
            throw new PdfValidationException("PDF_UNSUPPORTED", "Only files with .pdf extension are supported.");
        }

        // 3. Magic bytes signature check (%PDF-)
        if (pdfBytes.length < 5) {
            throw new PdfValidationException("PDF_MALFORMED", "File is too small to be a valid PDF.");
        }
        String header = new String(pdfBytes, 0, Math.min(pdfBytes.length, 10), StandardCharsets.US_ASCII);
        if (!header.startsWith("%PDF-")) {
            log.warn("PDF validation failed: missing %PDF- header signature. Found: {}", header);
            throw new PdfValidationException("PDF_MALFORMED", "The file is missing the standard PDF header signature.");
        }

        // 4. Tika MIME type detection
        String detectedMime = tika.detect(pdfBytes, filename);
        if (!properties.getAllowedMimeTypes().contains(detectedMime)) {
            log.warn("PDF validation failed: unsupported MIME type detected: {}", detectedMime);
            throw new PdfValidationException("PDF_UNSUPPORTED", "Invalid PDF content type: " + detectedMime);
        }

        // 5. PDFBox document structure, encryption, and page count check
        try (PDDocument doc = Loader.loadPDF(new RandomAccessReadBuffer(pdfBytes))) {
            if (doc.isEncrypted()) {
                log.warn("PDF validation failed: document is encrypted or password-protected: {}", filename);
                throw new PdfValidationException("PDF_ENCRYPTED", "Password-protected or encrypted PDFs cannot be processed.");
            }

            int pageCount = doc.getNumberOfPages();
            if (pageCount == 0) {
                log.warn("PDF validation failed: document has 0 pages: {}", filename);
                throw new PdfValidationException("PDF_EMPTY", "The PDF contains no pages.");
            }

            if (pageCount > properties.getMaxPages()) {
                log.warn("PDF validation failed: page count ({}) exceeds limit ({})", pageCount, properties.getMaxPages());
                throw new PdfValidationException(
                    "PDF_TOO_MANY_PAGES",
                    String.format("PDF contains %d pages, which exceeds the limit of %d pages.", pageCount, properties.getMaxPages())
                );
            }

            log.info("PDF validated successfully: {} (pages: {}, size: {} bytes)", filename, pageCount, pdfBytes.length);
            return new PdfValidationResult(true, pageCount, detectedMime, pdfBytes.length);

        } catch (PdfValidationException e) {
            throw e;
        } catch (IOException e) {
            log.warn("PDF validation failed: malformed PDF file ({}): {}", filename, e.getMessage());
            throw new PdfValidationException("PDF_MALFORMED", "This PDF is malformed or corrupted: " + e.getMessage(), e);
        }
    }
}
