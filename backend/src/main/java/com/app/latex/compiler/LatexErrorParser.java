package com.app.latex.compiler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class LatexErrorParser {

    private static final Logger log = LoggerFactory.getLogger(LatexErrorParser.class);

    // Matches ! <Error line> followed by l.<line_number> <snippet>
    // e.g.:
    // ! Undefined control sequence.
    // l.42 \badcommand
    private static final Pattern ERROR_BLOCK_PATTERN = Pattern.compile(
            "^!\\s*(.+?)(?:\\r?\\n(?:\\s{2,}.*?)*)?\\r?\\nl\\.(\\d+)\\s*(.*)$",
            Pattern.MULTILINE
    );

    // Matches generic TeX line error if preceding pattern misses
    private static final Pattern GENERIC_LINE_PATTERN = Pattern.compile(
            "l\\.(\\d+)\\s+(.+)",
            Pattern.MULTILINE
    );

    // Matches LaTeX Warnings: e.g., "LaTeX Warning: ... on input line 45."
    private static final Pattern WARNING_PATTERN = Pattern.compile(
            "^(?:LaTeX|Package [\\w-]+)\\s+Warning:\\s*(.+?)(?:\\s+on input line\\s+(\\d+))?\\.?$",
            Pattern.MULTILINE | Pattern.CASE_INSENSITIVE
    );

    public record ParsedOutput(
            List<CompileError> errors,
            List<String> warnings
    ) {}

    public ParsedOutput parse(String logContent) {
        if (logContent == null || logContent.isBlank()) {
            return new ParsedOutput(Collections.emptyList(), Collections.emptyList());
        }

        List<CompileError> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // Parse Errors
        Matcher errorMatcher = ERROR_BLOCK_PATTERN.matcher(logContent);
        while (errorMatcher.find()) {
            String rawMessage = errorMatcher.group(1).trim();
            int lineNumber;
            try {
                lineNumber = Integer.parseInt(errorMatcher.group(2).trim());
            } catch (NumberFormatException e) {
                lineNumber = 1;
            }
            String snippet = errorMatcher.group(3) != null ? errorMatcher.group(3).trim() : "";

            String cleanMessage = cleanErrorMessage(rawMessage);
            String errorType = categorizeError(rawMessage);

            errors.add(new CompileError(lineNumber, cleanMessage, errorType, snippet));
        }

        // If no structured errors matched but log contains "! ", attempt fallback
        if (errors.isEmpty() && logContent.contains("! ")) {
            int exclamationIdx = logContent.indexOf("! ");
            String sub = logContent.substring(exclamationIdx);
            String firstLine = sub.split("\\r?\\n")[0].substring(2).trim();

            Integer foundLine = null;
            String snippet = null;
            Matcher lineMatcher = GENERIC_LINE_PATTERN.matcher(sub);
            if (lineMatcher.find()) {
                try {
                    foundLine = Integer.parseInt(lineMatcher.group(1).trim());
                    snippet = lineMatcher.group(2).trim();
                } catch (NumberFormatException ignored) {}
            }

            errors.add(new CompileError(
                    foundLine != null ? foundLine : 1,
                    cleanErrorMessage(firstLine),
                    categorizeError(firstLine),
                    snippet
            ));
        }

        // Parse Warnings
        Matcher warnMatcher = WARNING_PATTERN.matcher(logContent);
        while (warnMatcher.find()) {
            String warnMsg = warnMatcher.group(1).trim();
            String lineNum = warnMatcher.group(2);
            if (lineNum != null) {
                warnings.add(String.format("Line %s: %s", lineNum, warnMsg));
            } else {
                warnings.add(warnMsg);
            }
        }

        return new ParsedOutput(errors, warnings);
    }

    private String cleanErrorMessage(String raw) {
        if (raw == null) return "Unknown compilation error";
        String cleaned = raw.replaceAll("\\s+", " ").trim();
        // Remove LaTeX internal error prefixes
        if (cleaned.startsWith("LaTeX Error: ")) {
            cleaned = cleaned.substring("LaTeX Error: ".length()).trim();
        } else if (cleaned.startsWith("Undefined control sequence.")) {
            cleaned = "Undefined control sequence";
        }
        return sanitizePaths(cleaned);
    }

    private String categorizeError(String raw) {
        if (raw == null) return "LATEX_ERROR";
        String lower = raw.toLowerCase();
        if (lower.contains("undefined control sequence")) return "UNDEFINED_CONTROL_SEQUENCE";
        if (lower.contains("file not found") || lower.contains("cannot find")) return "FILE_NOT_FOUND";
        if (lower.contains("emergency stop")) return "EMERGENCY_STOP";
        if (lower.contains("package")) return "PACKAGE_ERROR";
        if (lower.contains("missing $")) return "MISSING_MATH_DELIMITER";
        return "SYNTAX_ERROR";
    }

    public String sanitizePaths(String text) {
        if (text == null) return "";
        // Replace absolute local/docker host paths with generic paths
        return text
                .replaceAll("(?i)[a-z]:\\\\[^\\s:]+", "workspace")
                .replaceAll("/tmp/[\\w-]+", "/workspace")
                .replaceAll("/workspace/[\\w-]+/", "/workspace/");
    }
}
