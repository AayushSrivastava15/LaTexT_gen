package com.app.pdf.layout;

import java.util.List;

public record PdfColumnLayout(
    int columnIndex,
    float minX,
    float maxX,
    List<PdfLine> lines
) {}
