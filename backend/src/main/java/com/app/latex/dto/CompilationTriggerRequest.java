package com.app.latex.dto;

public record CompilationTriggerRequest(
    String compiler,
    String source,
    Long version
) {}
