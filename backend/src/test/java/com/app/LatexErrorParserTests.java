package com.app;

import com.app.latex.compiler.CompileError;
import com.app.latex.compiler.LatexErrorParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LatexErrorParserTests {

    private LatexErrorParser parser;

    @BeforeEach
    void setUp() {
        parser = new LatexErrorParser();
    }

    @Test
    void testParseUndefinedControlSequence() {
        String logContent = """
                This is XeTeX, Version 3.141592653 (TeX Live 2026)
                entering extended mode
                (./main.tex
                ! Undefined control sequence.
                l.42 \\badcommand
                                {test}
                ? 
                ! Emergency stop.
                """;

        LatexErrorParser.ParsedOutput output = parser.parse(logContent);
        assertNotNull(output);
        assertFalse(output.errors().isEmpty());

        CompileError err = output.errors().get(0);
        assertEquals(42, err.line());
        assertTrue(err.message().contains("Undefined control sequence"));
        assertEquals("UNDEFINED_CONTROL_SEQUENCE", err.errorType());
        assertTrue(err.rawSnippet().contains("\\badcommand"));
    }

    @Test
    void testParseGenericLatexError() {
        String logContent = """
                ! LaTeX Error: Environment nonexistent undefined.
                l.15 \\begin{nonexistent}
                """;

        LatexErrorParser.ParsedOutput output = parser.parse(logContent);
        assertFalse(output.errors().isEmpty());

        CompileError err = output.errors().get(0);
        assertEquals(15, err.line());
        assertTrue(err.message().contains("Environment nonexistent undefined"));
    }

    @Test
    void testParseWarnings() {
        String logContent = """
                LaTeX Warning: Reference 'fig:arch' on page 2 undefined on input line 55.
                Package hyperref Warning: Token not allowed in a PDF string on input line 88.
                """;

        LatexErrorParser.ParsedOutput output = parser.parse(logContent);
        assertEquals(2, output.warnings().size());
        assertTrue(output.warnings().get(0).contains("Line 55"));
        assertTrue(output.warnings().get(1).contains("Line 88"));
    }

    @Test
    void testSanitizePaths() {
        String leakedPath = "Error in file C:\\Users\\Administrator\\AppData\\Local\\Temp\\latex-sandbox-1234\\main.tex";
        String sanitized = parser.sanitizePaths(leakedPath);
        assertFalse(sanitized.contains("Users"));
        assertFalse(sanitized.contains("Administrator"));
        assertTrue(sanitized.contains("workspace"));
    }
}
