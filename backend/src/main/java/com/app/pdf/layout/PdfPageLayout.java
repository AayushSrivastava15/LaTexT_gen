package com.app.pdf.layout;

import java.util.List;

public record PdfPageLayout(
    int pageNumber,
    boolean isMultiColumn,
    List<PdfColumnLayout> columns,
    List<PdfLine> linesInReadingOrder
) {}
