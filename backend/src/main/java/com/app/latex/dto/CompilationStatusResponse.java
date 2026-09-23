package com.app.latex.dto;

import com.app.latex.compiler.CompileError;
import com.app.latex.service.CompilationJob;

import java.util.List;

public record CompilationStatusResponse(
    String jobId,
    String documentId,
    Long documentVersion,
    String status,
    String stage,
    int progress,
    String pdfUrl,
    Integer pages,
    Long size,
    Long durationMs,
    List<CompileError> errors,
    List<String> warnings,
    String compilerLog
) {
    public static CompilationStatusResponse fromJob(CompilationJob job) {
        if (job == null) return null;
        return new CompilationStatusResponse(
                job.getJobId(),
                job.getDocumentId(),
                job.getDocumentVersion(),
                job.getStatus().name(),
                job.getStage(),
                job.getProgress(),
                job.getPdfUrl(),
                job.getPages(),
                job.getSize(),
                job.getDuration(),
                job.getErrors(),
                job.getWarnings(),
                job.getCompilerLog()
        );
    }
}
