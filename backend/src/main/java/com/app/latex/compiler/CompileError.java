package com.app.latex.compiler;

import java.io.Serializable;

public record CompileError(
    Integer line,
    String message,
    String errorType,
    String rawSnippet
) implements Serializable {

    public static CompileError of(Integer line, String message) {
        return new CompileError(line, message, "LATEX_ERROR", null);
    }

    public static CompileError of(Integer line, String message, String errorType, String rawSnippet) {
        return new CompileError(line, message, errorType, rawSnippet);
    }
}
