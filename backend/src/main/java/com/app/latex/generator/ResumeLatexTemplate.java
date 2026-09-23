package com.app.latex.generator;

import com.app.document.model.CanonicalDocument;
import com.app.document.model.DocumentBlock;
import com.app.document.model.InlineSpan;
import com.app.document.model.ListItem;

import java.util.ArrayList;
import java.util.List;

public class ResumeLatexTemplate {

    public static boolean isResume(CanonicalDocument doc) {
        if (doc == null) return false;
        String templateId = doc.getTemplateId() != null ? doc.getTemplateId().toLowerCase() : "";
        String docClass = (doc.getSettings() != null && doc.getSettings().documentClass() != null)
                ? doc.getSettings().documentClass().toLowerCase() : "";

        return templateId.contains("resume") || docClass.contains("resume");
    }

    public static String generate(CanonicalDocument doc) {
        StringBuilder sb = new StringBuilder();

        // 1. Preamble for Professional ATS Resume
        sb.append("\\documentclass[11pt,a4paper]{article}\n\n");
        sb.append("\\usepackage{fontspec}\n");
        sb.append("\\usepackage{geometry}\n");
        sb.append("\\geometry{margin=0.75in}\n");
        sb.append("\\usepackage{hyperref}\n");
        sb.append("\\usepackage{enumitem}\n");
        sb.append("\\usepackage{titlesec}\n\n");

        sb.append("% Clean hyperref styling\n");
        sb.append("\\hypersetup{\n");
        sb.append("    colorlinks=true,\n");
        sb.append("    linkcolor=blue,\n");
        sb.append("    urlcolor=blue\n");
        sb.append("}\n\n");

        sb.append("% Professional resume section format with dividing rule\n");
        sb.append("\\titleformat{\\section}{\\large\\bfseries\\uppercase}{}{0em}{}[\\titlerule]\n");
        sb.append("\\titlespacing{\\section}{0pt}{12pt}{4pt}\n");
        sb.append("\\titleformat{\\subsection}{\\bfseries}{}{0em}{}\n");
        sb.append("\\titlespacing{\\subsection}{0pt}{6pt}{2pt}\n\n");

        sb.append("% Tight ATS-friendly bullet spacing\n");
        sb.append("\\setlist[itemize]{leftmargin=*,noitemsep,topsep=2pt,partopsep=0pt}\n");
        sb.append("\\setlength{\\parindent}{0pt}\n");
        sb.append("\\setlength{\\parskip}{3pt}\n\n");

        sb.append("\\begin{document}\n\n");

        List<DocumentBlock> blocks = doc.getBlocks() != null ? doc.getBlocks() : List.of();
        boolean isFirstHeading = true;

        for (int i = 0; i < blocks.size(); i++) {
            DocumentBlock block = blocks.get(i);
            if (block == null || block.getType() == null) continue;

            switch (block.getType()) {
                case HEADING -> {
                    String text = renderInline(block.getContent());
                    int level = block.getLevel() != null ? block.getLevel() : 1;
                    if (isFirstHeading && level == 1) {
                        sb.append(String.format("\\begin{center}{\\LARGE\\bfseries %s}\\end{center}\n\n", text));
                        isFirstHeading = false;
                    } else if (level <= 2) {
                        sb.append(String.format("\\section*{%s}\n\n", text));
                    } else {
                        sb.append(String.format("\\subsection*{%s}\n\n", text));
                    }
                }
                case PARAGRAPH -> {
                    String text = renderInline(block.getContent());
                    if (text.isEmpty()) break;
                    if ("center".equalsIgnoreCase(block.getAlign()) || (i == 1 && !isFirstHeading)) {
                        sb.append(String.format("\\begin{center}\\small %s\\end{center}\n\n", text));
                    } else {
                        sb.append(text).append("\n\n");
                    }
                }
                case BULLET_LIST, ORDERED_LIST -> {
                    boolean isOrdered = block.getType() == com.app.document.model.BlockType.ORDERED_LIST;
                    String env = isOrdered ? "enumerate" : "itemize";
                    sb.append(String.format("\\begin{%s}\n", env));
                    if (block.getItems() != null) {
                        for (ListItem item : block.getItems()) {
                            sb.append(String.format("    \\item %s\n", renderInline(item.content())));
                        }
                    }
                    sb.append(String.format("\\end{%s}\n\n", env));
                }
                case DIVIDER -> sb.append("\\vspace{4pt}\n\n");
                case PAGE_BREAK -> sb.append("\\newpage\n\n");
                default -> {}
            }
        }

        sb.append("\\end{document}\n");
        return sb.toString();
    }

    private static String renderInline(List<InlineSpan> spans) {
        if (spans == null || spans.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (InlineSpan span : spans) {
            String text = LatexEscaper.escape(span.text());
            if (span.marks() != null) {
                boolean hasBold = span.marks().stream().anyMatch(m -> "bold".equalsIgnoreCase(m.type()));
                boolean hasItalic = span.marks().stream().anyMatch(m -> "italic".equalsIgnoreCase(m.type()));
                boolean hasUnderline = span.marks().stream().anyMatch(m -> "underline".equalsIgnoreCase(m.type()));
                com.app.document.model.TextMark link = span.marks().stream()
                        .filter(m -> "link".equalsIgnoreCase(m.type())).findFirst().orElse(null);

                if (hasUnderline) text = "\\underline{" + text + "}";
                if (hasItalic) text = "\\textit{" + text + "}";
                if (hasBold) text = "\\textbf{" + text + "}";
                if (link != null && link.attrs() != null && link.attrs().containsKey("href")) {
                    String rawHref = link.attrs().get("href");
                    String escapedHref = rawHref.replace("%", "\\%").replace("#", "\\#").replace("\\", "/");
                    text = String.format("\\href{%s}{%s}", escapedHref, text);
                }
            }
            sb.append(text);
        }
        return sb.toString().trim();
    }
}
