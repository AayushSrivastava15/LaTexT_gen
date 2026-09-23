package com.app.latex.compiler;

import com.app.latex.config.LatexCompilationProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class LatexCompilerDelegator implements LatexCompiler {

    private static final Logger log = LoggerFactory.getLogger(LatexCompilerDelegator.class);

    private final DockerLatexCompiler dockerCompiler;
    private final MockLatexCompiler mockCompiler;
    private final LatexCompilationProperties properties;

    public LatexCompilerDelegator(
            DockerLatexCompiler dockerCompiler,
            MockLatexCompiler mockCompiler,
            LatexCompilationProperties properties
    ) {
        this.dockerCompiler = dockerCompiler;
        this.mockCompiler = mockCompiler;
        this.properties = properties;
    }

    @Override
    public LatexCompileResult compile(LatexCompileRequest request) {
        LatexCompiler activeCompiler = getActiveCompiler();
        return activeCompiler.compile(request);
    }

    @Override
    public boolean isAvailable() {
        return getActiveCompiler().isAvailable();
    }

    public LatexCompiler getActiveCompiler() {
        String mode = properties.getMode();
        if ("docker".equalsIgnoreCase(mode)) {
            return dockerCompiler;
        } else if ("mock".equalsIgnoreCase(mode)) {
            return mockCompiler;
        } else {
            // "auto" mode: use docker if available, otherwise fallback smoothly to mock
            if (dockerCompiler.isAvailable()) {
                return dockerCompiler;
            } else {
                return mockCompiler;
            }
        }
    }
}
