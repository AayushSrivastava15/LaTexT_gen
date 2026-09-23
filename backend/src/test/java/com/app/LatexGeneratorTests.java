package com.app;

import com.app.document.model.*;
import com.app.latex.generator.LatexEscaper;
import com.app.latex.generator.LatexGenerator;
import com.app.latex.generator.LatexGeneratorImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LatexGeneratorTests {

    private LatexGenerator latexGenerator;

    @BeforeEach
    void setUp() {
        latexGenerator = new LatexGeneratorImpl();
    }

    @Test
    void testLatexEscaperSpecialCharacters() {
        String input = "Total: 100% of $50 & 5# items {test} _under_ ~approx~ ^pow^ \\backslash";
        String escaped = LatexEscaper.escape(input);

        assertTrue(escaped.contains("\\%"));
        assertTrue(escaped.contains("\\$"));
        assertTrue(escaped.contains("\\&"));
        assertTrue(escaped.contains("\\#"));
        assertTrue(escaped.contains("\\{test\\}"));
        assertTrue(escaped.contains("\\_under\\_"));
        assertTrue(escaped.contains("\\textasciitilde{}"));
        assertTrue(escaped.contains("\\textasciicircum{}"));
        assertTrue(escaped.contains("\\textbackslash{}"));
    }

    @Test
    void testGenerateLatexDocument() {
        CanonicalDocument doc = new CanonicalDocument();
        doc.setId("test-doc-1");
        doc.setTitle("Computer Science Paper & Analysis");
        doc.setSettings(DocumentSettings.defaultSettings());

        doc.setBlocks(List.of(
            DocumentBlock.heading("h1", 1, List.of(InlineSpan.of("Introduction & Background"))),
            DocumentBlock.paragraph("p1", "left", List.of(
                InlineSpan.of("This is "),
                InlineSpan.of("bold text", List.of(TextMark.of("bold"))),
                InlineSpan.of(" and "),
                InlineSpan.of("italic text", List.of(TextMark.of("italic"))),
                InlineSpan.of(".")
            )),
            DocumentBlock.list("l1", false, List.of(
                new ListItem("li1", List.of(InlineSpan.of("First bullet point"))),
                new ListItem("li2", List.of(InlineSpan.of("Second bullet point")))
            )),
            DocumentBlock.divider("d1")
        ));

        LatexGenerator.LatexResult result = latexGenerator.generate(doc);
        assertNotNull(result);
        String latex = result.latexSource();

        assertTrue(latex.contains("\\documentclass[11pt]{article}"));
        assertTrue(latex.contains("\\section{Introduction \\& Background}"));
        assertTrue(latex.contains("\\textbf{bold text}"));
        assertTrue(latex.contains("\\textit{italic text}"));
        assertTrue(latex.contains("\\begin{itemize}"));
        assertTrue(latex.contains("\\item First bullet point"));
        assertTrue(latex.contains("\\hrule"));
        assertTrue(latex.contains("\\end{document}"));
    }
}
