package com.app.pdf.model;

import java.util.List;

public record PdfAnalysisReport(
    List<PdfPage> pages,
    String documentTitle,
    String author,
    int totalPages,
    boolean isScanned,
    List<String> warnings
) {}
