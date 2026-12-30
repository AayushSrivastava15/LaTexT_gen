package com.app.latex.service;

import com.app.latex.compiler.CompileError;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Future;

public class CompilationJob {

    private final String jobId;
    private final String documentId;
    private final String ownerId;
    private final Long documentVersion;
    private final String compiler;
    private volatile CompilationStatus status;
    private volatile String stage;
    private volatile int progress;
    private volatile String pdfStoragePath;
    private volatile String pdfUrl;
    private volatile Integer pages;
    private volatile Long size;
    private volatile Long duration;
    private volatile List<CompileError> errors = Collections.emptyList();
    private volatile List<String> warnings = Collections.emptyList();
    private volatile String compilerLog;
    private final Instant createdAt;
    private volatile Instant completedAt;
    private transient volatile Future<?> future;

    public CompilationJob(String jobId, String documentId, Long documentVersion, String compiler) {
        this(jobId, documentId, null, documentVersion, compiler);
    }

    public CompilationJob(String jobId, String documentId, String ownerId, Long documentVersion, String compiler) {
        this.jobId = jobId;
        this.documentId = documentId;
        this.ownerId = ownerId;
        this.documentVersion = documentVersion != null ? documentVersion : 1L;
        this.compiler = compiler != null ? compiler : "XELATEX";
        this.status = CompilationStatus.QUEUED;
        this.stage = "QUEUED";
        this.progress = 0;
        this.createdAt = Instant.now();
    }

    public String getJobId() {
        return jobId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Long getDocumentVersion() {
        return documentVersion;
    }

    public String getCompiler() {
        return compiler;
    }

    public CompilationStatus getStatus() {
        return status;
    }

    public void setStatus(CompilationStatus status) {
        this.status = status;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public String getPdfStoragePath() {
        return pdfStoragePath;
    }

    public void setPdfStoragePath(String pdfStoragePath) {
        this.pdfStoragePath = pdfStoragePath;
    }

    public String getPdfUrl() {
        return pdfUrl;
    }

    public void setPdfUrl(String pdfUrl) {
        this.pdfUrl = pdfUrl;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public Long getDuration() {
        return duration;
    }

    public void setDuration(Long duration) {
        this.duration = duration;
    }

    public List<CompileError> getErrors() {
        return errors;
    }

    public void setErrors(List<CompileError> errors) {
        this.errors = errors != null ? errors : Collections.emptyList();
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings != null ? warnings : Collections.emptyList();
    }

    public String getCompilerLog() {
        return compilerLog;
    }

    public void setCompilerLog(String compilerLog) {
        this.compilerLog = compilerLog;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public Future<?> getFuture() {
        return future;
    }

    public void setFuture(Future<?> future) {
        this.future = future;
    }
}
