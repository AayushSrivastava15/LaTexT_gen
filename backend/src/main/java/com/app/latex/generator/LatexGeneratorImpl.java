package com.app.latex.generator;

import com.app.document.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class LatexGeneratorImpl implements LatexGenerator {

    @Override
    public LatexResult generate(CanonicalDocument doc) {
        if (ResumeLatexTemplate.isResume(doc)) {
            return new LatexResult(ResumeLatexTemplate.generate(doc), doc.getAssets(), doc.getMetadata());
        }

        StringBuilder sb = new StringBuilder();

        // Build robust XeLaTeX preamble
        LatexPreambleBuilder preambleBuilder = LatexPreambleBuilder.fromDocument(doc);
        sb.append(preambleBuilder.buildHeader());

        // Body blocks
        List<String> renderedBlocks = new ArrayList<>();
        if (doc.getBlocks() != null) {
            for (DocumentBlock block : doc.getBlocks()) {
                String rendered = renderBlock(block, 0);
                if (rendered != null && !rendered.trim().isEmpty()) {
                    renderedBlocks.add(rendered);
                }
            }
        }

        sb.append(String.join("\n\n", renderedBlocks));
        sb.append(preambleBuilder.buildFooter());

        return new LatexResult(sb.toString(), doc.getAssets(), doc.getMetadata());
    }

    private String renderBlock(DocumentBlock block, int indentLevel) {
        if (block == null || block.getType() == null) return "";
        String indent = "    ".repeat(indentLevel);

        switch (block.getType()) {
            case HEADING -> {
                int level = block.getLevel() != null ? block.getLevel() : 1;
                String headingContent = renderInlineSpans(block.getContent()).trim();
                return switch (level) {
                    case 1 -> String.format("%s\\section{%s}", indent, headingContent);
                    case 2 -> String.format("%s\\subsection{%s}", indent, headingContent);
                    case 3 -> String.format("%s\\subsubsection{%s}", indent, headingContent);
                    default -> String.format("%s\\section{%s}", indent, headingContent);
                };
            }

            case PARAGRAPH -> {
                String text = renderInlineSpans(block.getContent()).trim();
                if (text.isEmpty()) return "";

                if ("center".equalsIgnoreCase(block.getAlign())) {
                    return String.format("%s\\begin{center}\n%s    %s\n%s\\end{center}", indent, indent, text, indent);
                } else if ("right".equalsIgnoreCase(block.getAlign())) {
                    return String.format("%s\\begin{flushright}\n%s    %s\n%s\\end{flushright}", indent, indent, text, indent);
                } else {
                    return indent + text;
                }
            }

            case BULLET_LIST, ORDERED_LIST -> {
                boolean ordered = block.getType() == BlockType.ORDERED_LIST;
                String env = ordered ? "enumerate" : "itemize";
                StringBuilder listSb = new StringBuilder();
                listSb.append(String.format("%s\\begin{%s}\n", indent, env));

                if (block.getItems() != null) {
                    for (ListItem item : block.getItems()) {
                        String itemText = renderInlineSpans(item.content()).trim();
                        listSb.append(String.format("%s    \\item %s\n", indent, itemText));

                        if (item.nestedList() != null) {
                            String nested = renderBlock(item.nestedList(), indentLevel + 1);
                            listSb.append(nested).append("\n");
                        }
                    }
                }

                listSb.append(String.format("%s\\end{%s}", indent, env));
                return listSb.toString();
            }

            case QUOTE -> {
                String quoteText = renderInlineSpans(block.getContent()).trim();
                if (quoteText.isEmpty()) return "";
                return String.format("%s\\begin{quote}\n%s    %s\n%s\\end{quote}", indent, indent, quoteText, indent);
            }

            case DIVIDER -> {
                return indent + "\\hrule";
            }

            case PAGE_BREAK -> {
                return indent + "\\newpage";
            }

            case IMAGE -> {
                String imgPath = block.getUrl() != null ? block.getUrl() : (block.getAssetId() != null ? block.getAssetId() : "image");
                return String.format("%s\\begin{center}\n%s    \\includegraphics[width=0.8\\linewidth]{%s}\n%s\\end{center}",
                    indent, indent, imgPath, indent);
            }

            case CODE -> {
                String codeContent = block.getCode() != null ? block.getCode() : "";
                return String.format("%s\\begin{verbatim}\n%s\n%s\\end{verbatim}", indent, codeContent, indent);
            }

            default -> {
                return "";
            }
        }
    }

    private String renderInlineSpans(List<InlineSpan> spans) {
        if (spans == null || spans.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        for (InlineSpan span : spans) {
            String text = LatexEscaper.escape(span.text());

            if (span.marks() != null && !span.marks().isEmpty()) {
                boolean hasBold = span.marks().stream().anyMatch(m -> "bold".equalsIgnoreCase(m.type()));
                boolean hasItalic = span.marks().stream().anyMatch(m -> "italic".equalsIgnoreCase(m.type()));
                boolean hasUnderline = span.marks().stream().anyMatch(m -> "underline".equalsIgnoreCase(m.type()));
                TextMark linkMark = span.marks().stream().filter(m -> "link".equalsIgnoreCase(m.type())).findFirst().orElse(null);

                if (hasUnderline) {
                    text = "\\underline{" + text + "}";
                }
                if (hasItalic) {
                    text = "\\textit{" + text + "}";
                }
                if (hasBold) {
                    text = "\\textbf{" + text + "}";
                }
                if (linkMark != null && linkMark.attrs() != null && linkMark.attrs().containsKey("href")) {
                    String rawHref = linkMark.attrs().get("href");
                    String escapedHref = rawHref.replace("%", "\\%").replace("#", "\\#").replace("\\", "/");
                    text = String.format("\\href{%s}{%s}", escapedHref, text);
                }
            }
            sb.append(text);
        }
        return sb.toString();
    }
}
