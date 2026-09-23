package com.app.document.dto;

public record CompileResult(
    String jobId,
    String status,
    String pdfUrl,
    Long compilationTimeMs,
    String compilerLog
) {
    public static CompileResult success(String jobId, String pdfUrl, long durationMs, String log) {
        return new CompileResult(jobId, "SUCCESS", pdfUrl, durationMs, log);
    }
}
