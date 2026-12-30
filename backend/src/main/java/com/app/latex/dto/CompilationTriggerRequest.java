package com.app.latex.dto;

import jakarta.validation.constraints.Size;

public record CompilationTriggerRequest(
    @Size(max = 32, message = "Invalid compiler identifier")
    String compiler,
    @Size(max = 500_000, message = "LaTeX source exceeds maximum allowed size")
    String source,
    Long version
) {}
