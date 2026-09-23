package com.app.latex.service;

import com.app.document.dto.CompileResult;
import com.app.document.dto.GenerateLatexResponse;
import com.app.document.model.CanonicalDocument;
import com.app.latex.compiler.LatexCompileRequest;
import com.app.latex.compiler.LatexCompileResult;
import com.app.latex.compiler.LatexCompiler;
import com.app.latex.generator.LatexGenerator;
import org.springframework.stereotype.Service;

@Service
public class LatexService {

    private final LatexGenerator latexGenerator;
    private final LatexCompiler latexCompiler;

    public LatexService(LatexGenerator latexGenerator, LatexCompiler latexCompiler) {
        this.latexGenerator = latexGenerator;
        this.latexCompiler = latexCompiler;
    }

    public GenerateLatexResponse generateLatex(CanonicalDocument doc) {
        LatexGenerator.LatexResult result = latexGenerator.generate(doc);
        return GenerateLatexResponse.of(doc.getId(), result.latexSource());
    }

    public CompileResult compile(String documentId, String latexSource) {
        LatexCompileRequest request = LatexCompileRequest.of(documentId, latexSource);
        LatexCompileResult result = latexCompiler.compile(request);
        if (result.success()) {
            return CompileResult.success(
                    result.jobId(),
                    result.pdfPath() != null ? result.pdfPath() : String.format("/api/documents/%s/pdf", documentId),
                    result.durationMs(),
                    result.logContent()
            );
        } else {
            return new CompileResult(
                    result.jobId(),
                    "FAILED",
                    null,
                    result.durationMs(),
                    result.logContent()
            );
        }
    }
}
