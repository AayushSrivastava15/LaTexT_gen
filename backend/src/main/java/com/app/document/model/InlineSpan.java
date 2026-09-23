package com.app.document.model;

import java.util.List;

public record InlineSpan(
    String text,
    List<TextMark> marks
) {
    public static InlineSpan of(String text) {
        return new InlineSpan(text, List.of());
    }

    public static InlineSpan of(String text, List<TextMark> marks) {
        return new InlineSpan(text, marks);
    }
}
