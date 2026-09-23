package com.app;

import com.app.pdf.config.PdfProcessingProperties;
import com.app.pdf.exception.PdfValidationException;
import com.app.pdf.validation.PdfValidationService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class PdfValidationServiceTests {

    private PdfValidationService validationService;
    private PdfProcessingProperties properties;

    @BeforeEach
    void setUp() {
        properties = new PdfProcessingProperties();
        properties.setMaxSizeMb(5);
        properties.setMaxPages(10);
        validationService = new PdfValidationService(properties);
    }

    private byte[] createSimpleValidPdf() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText("Hello Validation Test");
                stream.endText();
            }
            doc.save(baos);
        }
        return baos.toByteArray();
    }

    @Test
    void testValidPdfAccepted() throws IOException {
        byte[] pdf = createSimpleValidPdf();
        var result = validationService.validate(pdf, "resume.pdf");

        assertTrue(result.valid());
        assertEquals(1, result.pageCount());
        assertEquals("application/pdf", result.mimeType());
    }

    @Test
    void testEmptyPdfThrowsPdfEmpty() {
        PdfValidationException ex = assertThrows(PdfValidationException.class, () ->
            validationService.validate(new byte[0], "empty.pdf")
        );
        assertEquals("PDF_EMPTY", ex.getErrorCode());
    }

    @Test
    void testNonPdfExtensionThrowsPdfUnsupported() throws IOException {
        byte[] pdf = createSimpleValidPdf();
        PdfValidationException ex = assertThrows(PdfValidationException.class, () ->
            validationService.validate(pdf, "document.docx")
        );
        assertEquals("PDF_UNSUPPORTED", ex.getErrorCode());
    }

    @Test
    void testMalformedHeaderThrowsPdfMalformed() {
        byte[] corrupt = "This is not a pdf file at all".getBytes();
        PdfValidationException ex = assertThrows(PdfValidationException.class, () ->
            validationService.validate(corrupt, "corrupt.pdf")
        );
        assertEquals("PDF_MALFORMED", ex.getErrorCode());
    }

    @Test
    void testExceedingPageLimitThrowsPdfTooManyPages() throws IOException {
        properties.setMaxPages(2);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < 4; i++) {
                doc.addPage(new PDPage());
            }
            doc.save(baos);
        }

        PdfValidationException ex = assertThrows(PdfValidationException.class, () ->
            validationService.validate(baos.toByteArray(), "long.pdf")
        );
        assertEquals("PDF_TOO_MANY_PAGES", ex.getErrorCode());
    }
}
