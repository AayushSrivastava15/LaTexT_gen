package com.app.latex.compiler;

public enum CompilationStrategy {
    SINGLE_PASS,
    TWO_PASS,
    BIBLIOGRAPHY_PASS;

    public static CompilationStrategy fromString(String val) {
        if (val == null || val.isBlank()) return SINGLE_PASS;
        try {
            return CompilationStrategy.valueOf(val.toUpperCase());
        } catch (IllegalArgumentException e) {
            return SINGLE_PASS;
        }
    }
}
