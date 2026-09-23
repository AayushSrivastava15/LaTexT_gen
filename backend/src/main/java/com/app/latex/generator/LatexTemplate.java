package com.app.latex.generator;

import java.util.List;
import java.util.Set;

public record LatexTemplate(
        String name,
        String documentClass,
        String defaultFontSize,
        String defaultMargin,
        Set<String> requiredPackages,
        String defaultFontFamily
) {
    public static LatexTemplate article() {
        return new LatexTemplate(
                "Standard Article",
                "article",
                "11pt",
                "1in",
                Set.of("fontspec", "geometry", "graphicx", "hyperref", "enumitem"),
                "DejaVu Sans"
        );
    }

    public static LatexTemplate report() {
        return new LatexTemplate(
                "Formal Report",
                "report",
                "11pt",
                "1in",
                Set.of("fontspec", "geometry", "graphicx", "hyperref", "enumitem", "titlesec"),
                "DejaVu Sans"
        );
    }
}
