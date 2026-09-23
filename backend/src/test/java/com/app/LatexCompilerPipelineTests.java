package com.app;

import com.app.latex.compiler.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LatexCompilerPipelineTests {

    private MockLatexCompiler compiler;

    @BeforeEach
    void setUp() {
        compiler = new MockLatexCompiler(new LatexErrorParser());
    }

    @Test
    void testCompilerGoldenTest_MinimalHelloWorld() throws Exception {
        String source = """
                \\documentclass{article}
                \\begin{document}
                Hello World
                \\end{document}
                """;

        LatexCompileRequest req = new LatexCompileRequest(
                source, "doc-test-01", 1L, "main.tex", "XELATEX", 20, Map.of(), CompilationStrategy.SINGLE_PASS
        );

        LatexCompileResult result = compiler.compile(req);

        // Verify compilation outcome
        assertTrue(result.success(), "Minimal document compilation must succeed");
        assertNotNull(result.pdfBytes(), "PDF bytes must be generated");
        assertTrue(result.pdfBytes().length > 0, "PDF size must be greater than 0");
        assertTrue(result.pages() >= 1, "Page count must be >= 1");

        // Verify valid PDF structure with Apache PDFBox
        try (PDDocument pdDoc = Loader.loadPDF(result.pdfBytes())) {
            assertEquals(1, pdDoc.getNumberOfPages());
        }
    }

    @Test
    void testUnicodeTextCompilation() throws Exception {
        String source = """
                \\documentclass{article}
                \\usepackage{fontspec}
                \\begin{document}
                \\title{Unicode Verification}
                \\author{Aayush Srivastava}
                \\section{State Overview}
                Uttar Pradesh
                Bharat
                \\end{document}
                """;

        LatexCompileRequest req = new LatexCompileRequest(
                source, "doc-unicode-01", 1L, "main.tex", "XELATEX", 20, Map.of(), CompilationStrategy.SINGLE_PASS
        );

        LatexCompileResult result = compiler.compile(req);
        assertTrue(result.success());
        assertNotNull(result.pdfBytes());
        assertTrue(result.pdfBytes().length > 0);
    }

    @Test
    void testImageInclusionGoldenTest() throws Exception {
        byte[] fakeImageBytes = new byte[]{ (byte) 0x89, 0x50, 0x4E, 0x47 }; // PNG magic bytes
        String source = """
                \\documentclass{article}
                \\usepackage{graphicx}
                \\begin{document}
                \\includegraphics[width=0.8\\linewidth]{assets/figure1.png}
                \\end{document}
                """;

        LatexCompileRequest req = new LatexCompileRequest(
                source,
                "doc-img-01",
                1L,
                "main.tex",
                "XELATEX",
                20,
                Map.of("assets/figure1.png", fakeImageBytes),
                CompilationStrategy.SINGLE_PASS
        );

        LatexCompileResult result = compiler.compile(req);
        assertTrue(result.success());
        assertNotNull(result.pdfBytes());
    }

    @Test
    void testMissingAssetFailure() {
        String source = """
                \\documentclass{article}
                \\usepackage{graphicx}
                \\begin{document}
                \\includegraphics{assets/missing_image.png}
                \\end{document}
                """;

        LatexCompileRequest req = new LatexCompileRequest(
                source, "doc-missing-img", 1L, "main.tex", "XELATEX", 20, Map.of(), CompilationStrategy.SINGLE_PASS
        );

        LatexCompileResult result = compiler.compile(req);
        assertFalse(result.success());
        assertFalse(result.errors().isEmpty());
    }

    @Test
    void testInvalidLatexUndefinedControlSequence() {
        String source = """
                \\documentclass{article}
                \\begin{document}
                Line 1
                \\badcommand{broken}
                Line 3
                \\end{document}
                """;

        LatexCompileRequest req = new LatexCompileRequest(
                source, "doc-err-01", 1L, "main.tex", "XELATEX", 20, Map.of(), CompilationStrategy.SINGLE_PASS
        );

        LatexCompileResult result = compiler.compile(req);
        assertFalse(result.success());
        assertFalse(result.errors().isEmpty());

        CompileError firstError = result.errors().get(0);
        assertEquals(4, firstError.line(), "Error line must point to line 4 where \\badcommand was used");
        assertEquals("UNDEFINED_CONTROL_SEQUENCE", firstError.errorType());
    }

    @Test
    void testTimeoutHandling() {
        String source = """
                \\documentclass{article}
                \\begin{document}
                \\simulate{timeout}
                \\end{document}
                """;

        LatexCompileRequest req = new LatexCompileRequest(
                source, "doc-timeout-01", 1L, "main.tex", "XELATEX", 20, Map.of(), CompilationStrategy.SINGLE_PASS
        );

        LatexCompileResult result = compiler.compile(req);
        assertFalse(result.success());
        assertEquals("TIMEOUT", result.errors().get(0).errorType());
    }
}
