package com.app.export.docx;

import com.app.document.model.CanonicalDocument;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class DocxExportService {

    public byte[] exportToDocx(CanonicalDocument doc) {
        // Architecture stub for Part 2 POI / docx4j integration
        String placeholder = "DOCX binary representation for: " + doc.getTitle();
        return placeholder.getBytes(StandardCharsets.UTF_8);
    }
}
