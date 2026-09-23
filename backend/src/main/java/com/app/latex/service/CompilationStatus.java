package com.app.latex.service;

public enum CompilationStatus {
    QUEUED,
    PREPARING,
    COMPILING,
    PROCESSING_OUTPUT,
    UPLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}
