package com.app.latex.compiler;

public interface LatexCompiler {

    /**
     * Compiles LaTeX source into PDF according to the given request.
     *
     * @param request Compilation request specifying source, document metadata, compiler engine, and timeout.
     * @return LatexCompileResult containing status, PDF bytes or storage path, page count, and errors/warnings.
     */
    LatexCompileResult compile(LatexCompileRequest request);

    /**
     * Checks if this compiler implementation is available in the current environment
     * (e.g. Docker daemon reachable, binary present, etc.)
     */
    boolean isAvailable();
}
