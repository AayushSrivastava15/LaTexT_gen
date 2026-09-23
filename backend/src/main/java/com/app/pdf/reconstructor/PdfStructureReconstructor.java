package com.app.pdf.reconstructor;

import com.app.document.model.*;
import com.app.pdf.config.PdfProcessingProperties;
import com.app.pdf.layout.PdfLayoutAnalyzer;
import com.app.pdf.layout.PdfLine;
import com.app.pdf.layout.PdfPageLayout;
import com.app.pdf.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PdfStructureReconstructor {

    private static final Logger log = LoggerFactory.getLogger(PdfStructureReconstructor.class);

    private static final Pattern BULLET_PATTERN = Pattern.compile("^([\\u2022\\u2023\\u25E6\\u2043\\u2219\\u25AA\\u25B8\\u2013\\u2014\\-\\•\\*])\\s+(.*)$");
    private static final Pattern ORDERED_PATTERN = Pattern.compile("^([0-9]+|[a-zA-Z])([\\.\\)])\\s+(.*)$");

    private final PdfProcessingProperties properties;
    private final PdfLayoutAnalyzer layoutAnalyzer;

    public PdfStructureReconstructor(PdfProcessingProperties properties, PdfLayoutAnalyzer layoutAnalyzer) {
        this.properties = properties;
        this.layoutAnalyzer = layoutAnalyzer;
    }

    public record ReconstructedDocument(
        List<DocumentBlock> blocks,
        double confidence,
        List<String> warnings
    ) {}

    public ReconstructedDocument reconstruct(PdfAnalysisReport report) {
        List<DocumentBlock> allBlocks = new ArrayList<>();
        List<String> warnings = new ArrayList<>(report.warnings());

        if (report.pages().isEmpty()) {
            return new ReconstructedDocument(List.of(), 0.0, List.of("The PDF contains no pages to reconstruct."));
        }

        if (report.isScanned()) {
            warnings.add("Scanned PDF detected. Selectable text is absent; document requires OCR.");
            return new ReconstructedDocument(List.of(), 0.15, warnings);
        }

        // 1. Calculate median body font size across entire document
        float bodyFontSize = calculateBodyFontSize(report);
        log.debug("Estimated median body font size: {} pt", bodyFontSize);

        // 2. Process page by page
        for (int pIdx = 0; pIdx < report.pages().size(); pIdx++) {
            PdfPage page = report.pages().get(pIdx);
            PdfPageLayout layout = layoutAnalyzer.analyzeLayout(page);

            // Reconstruct blocks from lines in reading order
            List<DocumentBlock> pageBlocks = reconstructPageBlocks(page, layout, bodyFontSize, warnings);
            allBlocks.addAll(pageBlocks);

            // Add images from this page
            if (page.imageElements() != null) {
                for (PdfImageElement img : page.imageElements()) {
                    String blockId = "img_" + UUID.randomUUID().toString().substring(0, 8);
                    allBlocks.add(DocumentBlock.image(
                        blockId,
                        img.assetId(),
                        "/api/storage/assets/" + img.assetId(),
                        "Extracted Image",
                        img.width(),
                        img.height()
                    ));
                }
            }

            // Insert page break between pages (except after last page)
            if (pIdx < report.pages().size() - 1 && !pageBlocks.isEmpty()) {
                allBlocks.add(DocumentBlock.pageBreak("pb_" + UUID.randomUUID().toString().substring(0, 8)));
            }
        }

        // 3. Compute heuristic confidence score
        double confidence = calculateConfidence(report, allBlocks);

        log.info("Reconstructed document: {} blocks, confidence: {}", allBlocks.size(), String.format("%.2f", confidence));
        return new ReconstructedDocument(allBlocks, confidence, warnings);
    }

    private List<DocumentBlock> reconstructPageBlocks(
            PdfPage page,
            PdfPageLayout layout,
            float bodyFontSize,
            List<String> warnings
    ) {
        List<DocumentBlock> blocks = new ArrayList<>();
        List<PdfLine> lines = layout.linesInReadingOrder();
        if (lines.isEmpty()) return blocks;

        List<PdfLine> currentParagraphLines = new ArrayList<>();
        List<ListItem> currentBulletItems = new ArrayList<>();
        List<ListItem> currentOrderedItems = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            PdfLine line = lines.get(i);
            String text = line.fullText().trim();
            if (text.isEmpty()) continue;

            // Check if this line is a heading
            int headingLevel = detectHeadingLevel(line, bodyFontSize, lines, i);

            // Check if this line is a bullet item
            Matcher bulletMatcher = BULLET_PATTERN.matcher(text);

            // Check if this line is an ordered list item
            Matcher orderedMatcher = ORDERED_PATTERN.matcher(text);

            if (headingLevel > 0) {
                // Flush accumulated paragraphs/lists
                flushParagraph(currentParagraphLines, blocks, page);
                flushLists(currentBulletItems, currentOrderedItems, blocks);

                String blockId = "h_" + UUID.randomUUID().toString().substring(0, 8);
                List<InlineSpan> content = createInlineSpans(line, page);
                blocks.add(DocumentBlock.heading(blockId, headingLevel, content));

            } else if (bulletMatcher.matches()) {
                flushParagraph(currentParagraphLines, blocks, page);
                if (!currentOrderedItems.isEmpty()) {
                    flushLists(currentBulletItems, currentOrderedItems, blocks);
                }

                String itemText = bulletMatcher.group(2).trim();
                String itemId = "li_" + UUID.randomUUID().toString().substring(0, 8);
                currentBulletItems.add(new ListItem(itemId, List.of(InlineSpan.of(itemText))));

            } else if (orderedMatcher.matches()) {
                flushParagraph(currentParagraphLines, blocks, page);
                if (!currentBulletItems.isEmpty()) {
                    flushLists(currentBulletItems, currentOrderedItems, blocks);
                }

                String itemText = orderedMatcher.group(3).trim();
                String itemId = "oli_" + UUID.randomUUID().toString().substring(0, 8);
                currentOrderedItems.add(new ListItem(itemId, List.of(InlineSpan.of(itemText))));

            } else {
                // Normal paragraph line
                flushLists(currentBulletItems, currentOrderedItems, blocks);

                // Check spacing between consecutive lines to decide whether to continue paragraph or break
                if (!currentParagraphLines.isEmpty()) {
                    PdfLine prev = currentParagraphLines.get(currentParagraphLines.size() - 1);
                    float vGap = line.y() - prev.getBottom();
                    if (vGap > (bodyFontSize * 1.6f)) {
                        flushParagraph(currentParagraphLines, blocks, page);
                    }
                }
                currentParagraphLines.add(line);
            }
        }

        // Flush remaining
        flushParagraph(currentParagraphLines, blocks, page);
        flushLists(currentBulletItems, currentOrderedItems, blocks);

        return blocks;
    }

    private int detectHeadingLevel(PdfLine line, float bodyFontSize, List<PdfLine> lines, int index) {
        String text = line.fullText().trim();
        if (text.length() > 85) return 0; // Headings are concise

        double score = 0;

        // Font size score
        float sizeRatio = line.averageFontSize() / bodyFontSize;
        if (sizeRatio >= 1.45f) score += 40;
        else if (sizeRatio >= 1.2f) score += 25;
        else if (sizeRatio >= 1.05f) score += 10;

        // Bold score
        if (line.isBold()) score += 25;

        // Brevity score
        if (text.length() < 35) score += 20;
        else if (text.length() < 60) score += 10;

        // All caps score (e.g. EDUCATION, EXPERIENCE, SKILLS)
        if (text.length() > 3 && text.equals(text.toUpperCase()) && text.matches(".*[A-Z].*")) {
            score += 20;
        }

        // Spacing before heading score
        if (index > 0) {
            PdfLine prev = lines.get(index - 1);
            float gap = line.y() - prev.getBottom();
            if (gap > (bodyFontSize * 1.2f)) score += 15;
        }

        if (score >= properties.getHeadingScoreThreshold()) {
            if (sizeRatio >= 1.35f || (text.equals(text.toUpperCase()) && sizeRatio >= 1.1f)) {
                return 1;
            } else if (sizeRatio >= 1.15f || line.isBold()) {
                return 2;
            } else {
                return 3;
            }
        }

        return 0;
    }

    private void flushParagraph(List<PdfLine> paragraphLines, List<DocumentBlock> blocks, PdfPage page) {
        if (paragraphLines.isEmpty()) return;

        List<InlineSpan> content = new ArrayList<>();
        for (int i = 0; i < paragraphLines.size(); i++) {
            PdfLine line = paragraphLines.get(i);
            content.addAll(createInlineSpans(line, page));
            if (i < paragraphLines.size() - 1) {
                content.add(InlineSpan.of(" "));
            }
        }

        String blockId = "p_" + UUID.randomUUID().toString().substring(0, 8);
        blocks.add(DocumentBlock.paragraph(blockId, "left", content));
        paragraphLines.clear();
    }

    private void flushLists(List<ListItem> bulletItems, List<ListItem> orderedItems, List<DocumentBlock> blocks) {
        if (!bulletItems.isEmpty()) {
            String blockId = "bl_" + UUID.randomUUID().toString().substring(0, 8);
            blocks.add(DocumentBlock.bulletList(blockId, new ArrayList<>(bulletItems)));
            bulletItems.clear();
        }
        if (!orderedItems.isEmpty()) {
            String blockId = "ol_" + UUID.randomUUID().toString().substring(0, 8);
            blocks.add(DocumentBlock.orderedList(blockId, new ArrayList<>(orderedItems)));
            orderedItems.clear();
        }
    }

    private List<InlineSpan> createInlineSpans(PdfLine line, PdfPage page) {
        List<InlineSpan> spans = new ArrayList<>();
        List<PdfTextElement> elements = line.elements();

        for (int i = 0; i < elements.size(); i++) {
            PdfTextElement el = elements.get(i);
            String wordText = el.text();

            List<TextMark> marks = new ArrayList<>();
            if (el.bold()) marks.add(TextMark.of("bold"));
            if (el.italic()) marks.add(TextMark.of("italic"));

            // Check if element intersects with a hyperlink annotation on this page
            if (page.linkElements() != null) {
                for (PdfLinkElement link : page.linkElements()) {
                    if (link.contains(el.x(), el.y())) {
                        marks.add(TextMark.of("link", Map.of("href", link.url())));
                        break;
                    }
                }
            }

            spans.add(InlineSpan.of(wordText, marks.isEmpty() ? null : marks));

            if (i < elements.size() - 1) {
                PdfTextElement next = elements.get(i + 1);
                if (next.x() - el.getRight() >= (el.fontSize() * 0.2f)) {
                    spans.add(InlineSpan.of(" "));
                }
            }
        }

        return spans;
    }

    private float calculateBodyFontSize(PdfAnalysisReport report) {
        List<Float> fontSizes = new ArrayList<>();
        for (PdfPage page : report.pages()) {
            if (page.textElements() != null) {
                for (PdfTextElement el : page.textElements()) {
                    fontSizes.add(el.fontSize());
                }
            }
        }
        if (fontSizes.isEmpty()) return 10.0f;
        Collections.sort(fontSizes);
        return fontSizes.get(fontSizes.size() / 2);
    }

    private double calculateConfidence(PdfAnalysisReport report, List<DocumentBlock> blocks) {
        if (blocks.isEmpty()) return 0.20;
        double confidence = 0.88;

        // If many headings and lists were successfully recognized
        long headingCount = blocks.stream().filter(b -> b.getType() == BlockType.HEADING).count();
        long listCount = blocks.stream().filter(b -> b.getType() == BlockType.BULLET_LIST || b.getType() == BlockType.ORDERED_LIST).count();

        if (headingCount > 0) confidence += 0.04;
        if (listCount > 0) confidence += 0.03;

        // Clamp to realistic range
        return Math.min(0.96, Math.max(0.40, confidence));
    }
}
