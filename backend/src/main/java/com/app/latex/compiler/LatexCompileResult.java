package com.app.latex.compiler;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public record LatexCompileResult(
    String jobId,
    boolean success,
    byte[] pdfBytes,
    String pdfPath,
    String logPath,
    String logContent,
    List<CompileError> errors,
    List<String> warnings,
    long durationMs,
    long outputSize,
    int pages
) implements Serializable {

    public LatexCompileResult {
        if (errors == null) errors = Collections.emptyList();
        if (warnings == null) warnings = Collections.emptyList();
    }

    public static LatexCompileResult success(
            String jobId,
            byte[] pdfBytes,
            String pdfPath,
            String logContent,
            long durationMs,
            int pages,
            List<String> warnings
    ) {
        long size = pdfBytes != null ? pdfBytes.length : 0L;
        return new LatexCompileResult(
                jobId,
                true,
                pdfBytes,
                pdfPath,
                null,
                logContent,
                Collections.emptyList(),
                warnings != null ? warnings : Collections.emptyList(),
                durationMs,
                size,
                pages
        );
    }

    public static LatexCompileResult failure(
            String jobId,
            String logContent,
            List<CompileError> errors,
            List<String> warnings,
            long durationMs
    ) {
        return new LatexCompileResult(
                jobId,
                false,
                null,
                null,
                null,
                logContent,
                errors != null ? errors : Collections.emptyList(),
                warnings != null ? warnings : Collections.emptyList(),
                durationMs,
                0L,
                0
        );
    }
}
