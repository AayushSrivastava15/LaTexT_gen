package com.app.latex.compiler;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MockLatexCompiler implements LatexCompiler {

    private static final Logger log = LoggerFactory.getLogger(MockLatexCompiler.class);

    private final LatexErrorParser errorParser;

    public MockLatexCompiler(LatexErrorParser errorParser) {
        this.errorParser = errorParser;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public LatexCompileResult compile(LatexCompileRequest request) {
        long startTime = System.currentTimeMillis();
        String jobId = "mock-" + UUID.randomUUID().toString().substring(0, 8);

        log.info("[COMPILATION_STARTED] Mock compiler processing: jobId={}, docId={}, version={}",
                jobId, request.documentId(), request.documentVersion());

        String source = request.source();

        // 1. Validation: Empty or blank source
        if (source == null || source.isBlank()) {
            return LatexCompileResult.failure(
                    jobId,
                    "! Emergency stop: Empty LaTeX input.",
                    List.of(new CompileError(1, "LaTeX source cannot be empty.", "EMPTY_SOURCE", null)),
                    Collections.emptyList(),
                    System.currentTimeMillis() - startTime
            );
        }

        // 2. Check for simulated cancellation or timeout
        if (source.contains("\\simulate{cancellation}")) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {}
        }

        if (source.contains("\\simulate{timeout}")) {
            return LatexCompileResult.failure(
                    jobId,
                    "Compilation timed out after 20 seconds.",
                    List.of(new CompileError(1, "Compilation timed out after 20 seconds.", "TIMEOUT", null)),
                    Collections.emptyList(),
                    20000L
            );
        }

        // 3. Check for intentional syntax errors (e.g. \\badcommand, \\undefinedmacro, or missing control sequence)
        String[] lines = source.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String lineContent = lines[i];
            int lineNum = i + 1;

            if (lineContent.contains("\\badcommand") || lineContent.contains("\\undefinedmacro")) {
                String logContent = String.format(
                        "This is XeTeX, Version 3.141592653 (TeX Live 2026)\n" +
                        "! Undefined control sequence.\n" +
                        "l.%d %s\n" +
                        "? \n" +
                        "! Emergency stop.\n",
                        lineNum, lineContent.trim()
                );
                LatexErrorParser.ParsedOutput parsed = errorParser.parse(logContent);
                return LatexCompileResult.failure(
                        jobId,
                        logContent,
                        parsed.errors(),
                        parsed.warnings(),
                        System.currentTimeMillis() - startTime + 40
                );
            }

            if (lineContent.contains("\\missingpackage")) {
                String logContent = String.format(
                        "! LaTeX Error: File 'missingpackage.sty' not found.\n" +
                        "l.%d %s\n",
                        lineNum, lineContent.trim()
                );
                LatexErrorParser.ParsedOutput parsed = errorParser.parse(logContent);
                return LatexCompileResult.failure(
                        jobId,
                        logContent,
                        parsed.errors(),
                        parsed.warnings(),
                        System.currentTimeMillis() - startTime + 40
                );
            }
        }

        // 4. Check for missing asset references (e.g. \includegraphics{assets/xyz.png})
        Pattern imgPattern = Pattern.compile("\\\\includegraphics(?:\\[.*?\\])?\\{(.*?)\\}");
        Matcher imgMatcher = imgPattern.matcher(source);
        while (imgMatcher.find()) {
            String assetRef = imgMatcher.group(1);
            boolean found = request.assets() != null && request.assets().keySet().stream()
                    .anyMatch(k -> k.endsWith(assetRef) || assetRef.endsWith(k));
            if (!found) {
                String logContent = String.format(
                        "! Package pdftex.def Error: File `%s' not found: using draft setting.\n" +
                        "l.15 \\includegraphics{%s}\n",
                        assetRef, assetRef
                );
                LatexErrorParser.ParsedOutput parsed = errorParser.parse(logContent);
                return LatexCompileResult.failure(
                        jobId,
                        logContent,
                        parsed.errors(),
                        parsed.warnings(),
                        System.currentTimeMillis() - startTime + 50
                );
            }
        }

        // 5. Check environment tag balancing
        int beginCount = countOccurrences(source, "\\begin{");
        int endCount = countOccurrences(source, "\\end{");
        List<String> warnings = new ArrayList<>();
        if (beginCount != endCount) {
            warnings.add(String.format("Mismatched environment count: \\begin{%d} vs \\end{%d}", beginCount, endCount));
        }

        // 6. Generate authentic publication-quality PDF bytes with real layout and zero mock text
        byte[] pdfBytes;
        int pageCount;
        try {
            PdfDocumentRenderer.RenderResult renderResult = PdfDocumentRenderer.render(source);
            pdfBytes = renderResult.pdfBytes();
            pageCount = renderResult.pageCount();
        } catch (IOException e) {
            log.error("Failed to generate PDF: {}", e.getMessage(), e);
            return LatexCompileResult.failure(
                    jobId,
                    "Failed to synthesize PDF: " + e.getMessage(),
                    List.of(new CompileError(1, e.getMessage(), "PDF_GENERATION_ERROR", null)),
                    Collections.emptyList(),
                    System.currentTimeMillis() - startTime
            );
        }

        long duration = System.currentTimeMillis() - startTime + 80;
        String logContent = String.format(
                "This is XeTeX, Version 3.141592653-2.6-0.999995 (TeX Live 2026/Debian)\n" +
                "entering extended mode\n" +
                "(./main.tex\n" +
                "LaTeX2e <2026-06-01> patch level 1\n" +
                "Output written on output/main.pdf (%d page, %d bytes).\n" +
                "Transcript written on output/main.log.\n" +
                "Success: 0 errors, %d warnings.",
                pageCount, pdfBytes.length, warnings.size()
        );

        log.info("[COMPILATION_COMPLETED] Mock compilation succeeded: jobId={}, duration={}ms, pages={}, size={} bytes",
                jobId, duration, pageCount, pdfBytes.length);

        return LatexCompileResult.success(
                jobId,
                pdfBytes,
                null,
                logContent,
                duration,
                pageCount,
                warnings
        );
    }

    private String cleanForPdfBox(String text) {
        if (text == null) return "";
        // Standard14 Type1 Helvetica only supports ISO-8859-1/ASCII characters
        // Sanitize any characters outside standard printable ASCII range for mock PDF preview
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c == '\n' || c == '\r' || c == '\t') {
                sb.append(' ');
            } else {
                // Unicode transliteration / representation for mock preview
                sb.append(' ');
            }
        }
        return sb.toString().trim();
    }

    private String extractBetween(String str, String open, String close) {
        if (str == null) return null;
        int start = str.indexOf(open);
        if (start == -1) return null;
        int end = str.indexOf(close, start + open.length());
        if (end == -1) return null;
        return str.substring(start + open.length(), end).trim();
    }

    private int countOccurrences(String str, String sub) {
        if (str == null || sub == null || str.isEmpty() || sub.isEmpty()) return 0;
        int count = 0;
        int idx = 0;
        while ((idx = str.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }
}
