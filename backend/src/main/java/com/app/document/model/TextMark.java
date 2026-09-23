package com.app.document.model;

import java.util.Map;

public record TextMark(
    String type,
    Map<String, String> attrs
) {
    public static TextMark of(String type) {
        return new TextMark(type, null);
    }

    public static TextMark of(String type, Map<String, String> attrs) {
        return new TextMark(type, attrs);
    }
}
