package com.app.pdf.reconstructor;

import com.app.document.model.BlockType;
import com.app.document.model.CanonicalDocument;
import com.app.document.model.DocumentBlock;
import com.app.document.model.DocumentMetadata;
import com.app.document.model.DocumentSettings;
import com.app.pdf.model.PdfAnalysisReport;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class PdfToDocumentMapper {

    public CanonicalDocument mapToCanonicalDocument(
            PdfAnalysisReport report,
            PdfStructureReconstructor.ReconstructedDocument reconstructed,
            String originalFilename
    ) {
        String docId = "doc-" + UUID.randomUUID().toString().substring(0, 8);
        String title = deriveTitle(report, reconstructed, originalFilename);

        CanonicalDocument doc = new CanonicalDocument();
        doc.setId(docId);
        doc.setTitle(title);
        doc.setVersion(1);
        doc.setSettings(DocumentSettings.defaultSettings());
        doc.setBlocks(reconstructed.blocks());

        DocumentMetadata metadata = new DocumentMetadata(
            report.author() != null ? report.author() : "Imported User",
            Instant.now().toString(),
            Instant.now().toString(),
            "Imported from " + originalFilename + " (" + report.totalPages() + " pages)",
            "ready",
            false,
            java.util.List.of("pdf-import")
        );
        doc.setMetadata(metadata);

        return doc;
    }

    private String deriveTitle(
            PdfAnalysisReport report,
            PdfStructureReconstructor.ReconstructedDocument reconstructed,
            String originalFilename
    ) {
        if (report.documentTitle() != null && !report.documentTitle().isBlank()) {
            return report.documentTitle().trim();
        }

        // Check if first block is a heading level 1
        if (!reconstructed.blocks().isEmpty()) {
            DocumentBlock first = reconstructed.blocks().get(0);
            if (first.getType() == BlockType.HEADING && first.getContent() != null && !first.getContent().isEmpty()) {
                StringBuilder sb = new StringBuilder();
                first.getContent().forEach(span -> sb.append(span.text()));
                String headingText = sb.toString().trim();
                if (headingText.length() > 0 && headingText.length() < 70) {
                    return headingText;
                }
            }
        }

        // Fallback to sanitized filename
        if (originalFilename != null && !originalFilename.isBlank()) {
            String sanitized = originalFilename.replaceAll("(?i)\\.pdf$", "").trim();
            sanitized = sanitized.replaceAll("[_\\-]+", " ");
            if (!sanitized.isBlank()) {
                return sanitized;
            }
        }

        return "Imported PDF Document";
    }
}
