package com.app.latex.compiler;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;

public record LatexCompileRequest(
    String source,
    String documentId,
    Long documentVersion,
    String fileName,
    String compiler,
    Integer timeoutSeconds,
    Map<String, byte[]> assets,
    CompilationStrategy strategy
) implements Serializable {

    public static final String DEFAULT_COMPILER = "XELATEX";
    public static final String DEFAULT_FILENAME = "main.tex";
    public static final int DEFAULT_TIMEOUT_SECONDS = 20;

    public LatexCompileRequest {
        if (fileName == null || fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            fileName = DEFAULT_FILENAME;
        }
        if (compiler == null || compiler.isBlank()) {
            compiler = DEFAULT_COMPILER;
        }
        if (timeoutSeconds == null || timeoutSeconds <= 0) {
            timeoutSeconds = DEFAULT_TIMEOUT_SECONDS;
        }
        if (assets == null) {
            assets = Collections.emptyMap();
        }
        if (strategy == null) {
            strategy = CompilationStrategy.SINGLE_PASS;
        }
        if (documentVersion == null) {
            documentVersion = 1L;
        }
    }

    public static LatexCompileRequest of(String documentId, String source) {
        return new LatexCompileRequest(source, documentId, 1L, DEFAULT_FILENAME, DEFAULT_COMPILER, DEFAULT_TIMEOUT_SECONDS, Collections.emptyMap(), CompilationStrategy.SINGLE_PASS);
    }

    public static LatexCompileRequest of(String documentId, Long version, String source) {
        return new LatexCompileRequest(source, documentId, version, DEFAULT_FILENAME, DEFAULT_COMPILER, DEFAULT_TIMEOUT_SECONDS, Collections.emptyMap(), CompilationStrategy.SINGLE_PASS);
    }
}
