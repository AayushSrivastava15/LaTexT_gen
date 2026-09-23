package com.app.document.model;

import java.util.Map;

public record DocumentSettings(
    String documentClass,
    String fontSize,
    String paperSize,
    Double lineSpacing,
    String fontFamily,
    Map<String, String> margins
) {
    public static DocumentSettings defaultSettings() {
        return new DocumentSettings(
            "article",
            "11pt",
            "a4paper",
            1.5,
            "Inter",
            Map.of("top", "1in", "bottom", "1in", "left", "1in", "right", "1in")
        );
    }
}
