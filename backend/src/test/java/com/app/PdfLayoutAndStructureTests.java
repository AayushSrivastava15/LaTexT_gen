package com.app;

import com.app.document.model.BlockType;
import com.app.document.model.CanonicalDocument;
import com.app.document.model.DocumentBlock;
import com.app.pdf.analyzer.PdfAnalyzer;
import com.app.pdf.config.PdfProcessingProperties;
import com.app.pdf.layout.PdfLayoutAnalyzer;
import com.app.pdf.layout.PdfLine;
import com.app.pdf.layout.PdfPageLayout;
import com.app.pdf.model.PdfAnalysisReport;
import com.app.pdf.model.PdfPage;
import com.app.pdf.model.PdfTextElement;
import com.app.pdf.reconstructor.PdfStructureReconstructor;
import com.app.pdf.reconstructor.PdfToDocumentMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PdfLayoutAndStructureTests {

    private PdfProcessingProperties properties;
    private PdfLayoutAnalyzer layoutAnalyzer;
    private PdfStructureReconstructor structureReconstructor;
    private PdfToDocumentMapper documentMapper;
    private PdfAnalyzer pdfAnalyzer;

    @BeforeEach
    void setUp() {
        properties = new PdfProcessingProperties();
        layoutAnalyzer = new PdfLayoutAnalyzer(properties);
        structureReconstructor = new PdfStructureReconstructor(properties, layoutAnalyzer);
        documentMapper = new PdfToDocumentMapper();
        pdfAnalyzer = new PdfAnalyzer();
    }

    private byte[] createSyntheticResumePdf() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                // Name (Heading 1)
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 18);
                stream.newLineAtOffset(50, 750);
                stream.showText("Alex Mercer");

                // Education (Heading 2)
                stream.newLineAtOffset(0, -35);
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 14);
                stream.showText("Education");

                // University (Paragraph)
                stream.newLineAtOffset(0, -22);
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                stream.showText("Amity University");

                // Skills (Heading 2)
                stream.newLineAtOffset(0, -30);
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 14);
                stream.showText("Skills");

                // Bullet points
                stream.newLineAtOffset(0, -20);
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                stream.showText("• Java");
                stream.newLineAtOffset(0, -16);
                stream.showText("• Spring Boot");
                stream.newLineAtOffset(0, -16);
                stream.showText("• React");

                stream.endText();
            }
            doc.save(baos);
        }
        return baos.toByteArray();
    }

    @Test
    void testResumeExtractionAndReconstruction() throws IOException {
        byte[] pdf = createSyntheticResumePdf();
        PdfAnalysisReport report = pdfAnalyzer.analyze(pdf, "resume.pdf");

        assertNotNull(report);
        assertFalse(report.isScanned());
        assertEquals(1, report.totalPages());

        var reconstructed = structureReconstructor.reconstruct(report);
        assertNotNull(reconstructed);
        assertTrue(reconstructed.confidence() > 0.70);
        assertFalse(reconstructed.blocks().isEmpty());

        // Check for presence of headings and bullet list
        boolean hasHeading1 = reconstructed.blocks().stream()
            .anyMatch(b -> b.getType() == BlockType.HEADING && Integer.valueOf(1).equals(b.getLevel()));
        boolean hasHeading2 = reconstructed.blocks().stream()
            .anyMatch(b -> b.getType() == BlockType.HEADING && Integer.valueOf(2).equals(b.getLevel()));
        boolean hasBulletList = reconstructed.blocks().stream()
            .anyMatch(b -> b.getType() == BlockType.BULLET_LIST);

        assertTrue(hasHeading1 || hasHeading2, "Should recognize resume headings");
        assertTrue(hasBulletList, "Should recognize bullet list of skills");

        // Map to Canonical Document
        CanonicalDocument doc = documentMapper.mapToCanonicalDocument(report, reconstructed, "resume.pdf");
        assertNotNull(doc.getTitle());
        assertEquals(1, doc.getVersion());
    }

    @Test
    void testColumnDetectionSeparation() {
        // Construct a synthetic 2-column page layout with text elements
        List<PdfTextElement> elements = new ArrayList<>();
        // Left column elements (X: 50..200, Y: 100..400)
        for (int i = 0; i < 5; i++) {
            elements.add(new PdfTextElement("Left line " + i, 50, 100 + (i * 30), 120, 12, 10, "Helvetica", false, false, "#000", 1));
        }
        // Right column elements (X: 400..550, Y: 100..400)
        for (int i = 0; i < 5; i++) {
            elements.add(new PdfTextElement("Right line " + i, 420, 100 + (i * 30), 120, 12, 10, "Helvetica", false, false, "#000", 1));
        }

        PdfPage page = new PdfPage(1, 600, 800, elements, List.of(), List.of());
        PdfPageLayout layout = layoutAnalyzer.analyzeLayout(page);

        assertTrue(layout.isMultiColumn(), "Should identify two columns separated by central gap");
        assertEquals(2, layout.columns().size());

        // Verify reading order: all Left column lines appear before Right column lines
        List<PdfLine> readingOrder = layout.linesInReadingOrder();
        assertTrue(readingOrder.get(0).fullText().contains("Left"));
        assertTrue(readingOrder.get(4).fullText().contains("Left"));
        assertTrue(readingOrder.get(5).fullText().contains("Right"));
    }
}
