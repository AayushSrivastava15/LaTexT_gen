package com.app.pdf.layout;

import com.app.pdf.config.PdfProcessingProperties;
import com.app.pdf.model.PdfPage;
import com.app.pdf.model.PdfTextElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class PdfLayoutAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(PdfLayoutAnalyzer.class);
    private final PdfProcessingProperties properties;

    public PdfLayoutAnalyzer(PdfProcessingProperties properties) {
        this.properties = properties;
    }

    public PdfPageLayout analyzeLayout(PdfPage page) {
        List<PdfTextElement> rawElements = page.textElements();
        if (rawElements == null || rawElements.isEmpty()) {
            return new PdfPageLayout(page.pageNumber(), false, List.of(), List.of());
        }

        // 1. Group text elements into horizontal lines
        List<PdfLine> lines = groupElementsIntoLines(rawElements);

        // 2. Detect columns and determine reading order
        return detectColumnsAndReadingOrder(page, lines);
    }

    private List<PdfLine> groupElementsIntoLines(List<PdfTextElement> elements) {
        // Sort elements primarily by Y, secondarily by X
        List<PdfTextElement> sorted = new ArrayList<>(elements);
        sorted.sort(Comparator.comparingDouble(PdfTextElement::y).thenComparingDouble(PdfTextElement::x));

        List<List<PdfTextElement>> lineBuckets = new ArrayList<>();
        for (PdfTextElement el : sorted) {
            boolean added = false;
            for (List<PdfTextElement> bucket : lineBuckets) {
                PdfTextElement first = bucket.get(0);
                float yTolerance = Math.max(2.0f, el.fontSize() * 0.4f);
                if (Math.abs(el.y() - first.y()) <= yTolerance) {
                    bucket.add(el);
                    added = true;
                    break;
                }
            }
            if (!added) {
                List<PdfTextElement> newBucket = new ArrayList<>();
                newBucket.add(el);
                lineBuckets.add(newBucket);
            }
        }

        List<PdfLine> resultLines = new ArrayList<>();
        for (List<PdfTextElement> bucket : lineBuckets) {
            bucket.sort(Comparator.comparingDouble(PdfTextElement::x));

            List<List<PdfTextElement>> segments = new ArrayList<>();
            List<PdfTextElement> currentSegment = new ArrayList<>();

            for (int i = 0; i < bucket.size(); i++) {
                PdfTextElement el = bucket.get(i);
                if (!currentSegment.isEmpty()) {
                    PdfTextElement prev = currentSegment.get(currentSegment.size() - 1);
                    float hGap = el.x() - prev.getRight();
                    if (hGap >= properties.getColumnGapThreshold()) {
                        segments.add(new ArrayList<>(currentSegment));
                        currentSegment.clear();
                    }
                }
                currentSegment.add(el);
            }
            if (!currentSegment.isEmpty()) {
                segments.add(currentSegment);
            }

            for (List<PdfTextElement> segment : segments) {
                float minX = Float.MAX_VALUE;
                float minY = Float.MAX_VALUE;
                float maxX = 0;
                float maxY = 0;
                float totalFontSize = 0;
                int boldCount = 0;
                int italicCount = 0;
                StringBuilder sb = new StringBuilder();

                for (int i = 0; i < segment.size(); i++) {
                    PdfTextElement el = segment.get(i);
                    minX = Math.min(minX, el.x());
                    minY = Math.min(minY, el.y());
                    maxX = Math.max(maxX, el.getRight());
                    maxY = Math.max(maxY, el.getBottom());
                    totalFontSize += el.fontSize();
                    if (el.bold()) boldCount++;
                    if (el.italic()) italicCount++;

                    if (i > 0) {
                        PdfTextElement prev = segment.get(i - 1);
                        float gap = el.x() - prev.getRight();
                        if (gap >= (prev.fontSize() * 0.2f)) {
                            sb.append(" ");
                        }
                    }
                    sb.append(el.text());
                }

                float avgFontSize = segment.isEmpty() ? 10 : (totalFontSize / segment.size());
                boolean isBold = (boldCount * 2) >= segment.size();
                boolean isItalic = (italicCount * 2) >= segment.size();

                resultLines.add(new PdfLine(
                    minX,
                    minY,
                    maxX - minX,
                    maxY - minY,
                    segment,
                    avgFontSize,
                    isBold,
                    isItalic,
                    sb.toString().trim()
                ));
            }
        }

        // Sort lines from top to bottom
        resultLines.sort(Comparator.comparingDouble(PdfLine::y));
        return resultLines;
    }

    private PdfPageLayout detectColumnsAndReadingOrder(PdfPage page, List<PdfLine> lines) {
        if (lines.size() < 6) {
            return new PdfPageLayout(page.pageNumber(), false, List.of(), lines);
        }

        float pageWidth = page.width();
        double columnGap = properties.getColumnGapThreshold();

        // Check for potential vertical split between 35% and 65% of page width
        float splitMin = pageWidth * 0.35f;
        float splitMax = pageWidth * 0.65f;

        List<PdfLine> headerLines = new ArrayList<>();
        List<PdfLine> leftLines = new ArrayList<>();
        List<PdfLine> rightLines = new ArrayList<>();
        List<PdfLine> footerLines = new ArrayList<>();

        // Candidate split line: midpoint around 50%
        float midSplit = pageWidth * 0.5f;

        // Check how many lines comfortably fall into left vs right column
        int leftCount = 0;
        int rightCount = 0;
        int spanningCount = 0;

        for (PdfLine line : lines) {
            if (line.x() < midSplit && line.getRight() > midSplit) {
                spanningCount++;
            } else if (line.getRight() <= (midSplit + (columnGap / 2))) {
                leftCount++;
            } else if (line.x() >= (midSplit - (columnGap / 2))) {
                rightCount++;
            }
        }

        boolean isMultiColumn = leftCount >= 3 && rightCount >= 3 &&
            spanningCount <= Math.max(2, lines.size() * 0.3);

        if (!isMultiColumn) {
            return new PdfPageLayout(page.pageNumber(), false, List.of(), lines);
        }

        log.debug("Multi-column layout detected on page {}: left={}, right={}, spanning={}",
            page.pageNumber(), leftCount, rightCount, spanningCount);

        // Partition lines into header, left column, right column, footer
        float leftMinY = Float.MAX_VALUE;
        float leftMaxY = 0;
        float rightMinY = Float.MAX_VALUE;
        float rightMaxY = 0;

        for (PdfLine line : lines) {
            if (line.getRight() <= midSplit + 10) {
                leftMinY = Math.min(leftMinY, line.y());
                leftMaxY = Math.max(leftMaxY, line.getBottom());
            } else if (line.x() >= midSplit - 10) {
                rightMinY = Math.min(rightMinY, line.y());
                rightMaxY = Math.max(rightMaxY, line.getBottom());
            }
        }

        float columnTopY = Math.min(leftMinY, rightMinY);
        float columnBottomY = Math.max(leftMaxY, rightMaxY);

        for (PdfLine line : lines) {
            if (line.getBottom() < columnTopY) {
                headerLines.add(line);
            } else if (line.y() > columnBottomY) {
                footerLines.add(line);
            } else if (line.getRight() <= midSplit + 15) {
                leftLines.add(line);
            } else if (line.x() >= midSplit - 15) {
                rightLines.add(line);
            } else {
                // Spanning in the middle: assign to header if near top, else left
                if (line.y() < (columnTopY + (columnBottomY - columnTopY) * 0.3f)) {
                    headerLines.add(line);
                } else {
                    leftLines.add(line);
                }
            }
        }

        headerLines.sort(Comparator.comparingDouble(PdfLine::y));
        leftLines.sort(Comparator.comparingDouble(PdfLine::y));
        rightLines.sort(Comparator.comparingDouble(PdfLine::y));
        footerLines.sort(Comparator.comparingDouble(PdfLine::y));

        List<PdfLine> readingOrder = new ArrayList<>();
        readingOrder.addAll(headerLines);
        readingOrder.addAll(leftLines);
        readingOrder.addAll(rightLines);
        readingOrder.addAll(footerLines);

        List<PdfColumnLayout> columns = List.of(
            new PdfColumnLayout(1, 0, midSplit, leftLines),
            new PdfColumnLayout(2, midSplit, pageWidth, rightLines)
        );

        return new PdfPageLayout(page.pageNumber(), true, columns, readingOrder);
    }
}
