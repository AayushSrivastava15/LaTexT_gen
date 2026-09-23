package com.app.pdf.analyzer;

import com.app.pdf.model.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDFontDescriptor;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.action.PDAction;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;

@Component
public class PdfAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(PdfAnalyzer.class);

    public PdfAnalysisReport analyze(byte[] pdfBytes, String originalFilename) throws IOException {
        log.info("Starting PDF analysis for: {} ({} bytes)", originalFilename, pdfBytes.length);

        try (PDDocument doc = Loader.loadPDF(new RandomAccessReadBuffer(pdfBytes))) {
            PDDocumentInformation info = doc.getDocumentInformation();
            String title = (info != null && info.getTitle() != null && !info.getTitle().isBlank())
                ? info.getTitle().trim()
                : null;
            String author = (info != null && info.getAuthor() != null && !info.getAuthor().isBlank())
                ? info.getAuthor().trim()
                : null;

            int numPages = doc.getNumberOfPages();
            List<PdfPage> pages = new ArrayList<>();
            List<String> warnings = new ArrayList<>();
            int totalCharacters = 0;

            for (int pageIdx = 0; pageIdx < numPages; pageIdx++) {
                int pageNum = pageIdx + 1;
                PDPage pdPage = doc.getPage(pageIdx);
                PDRectangle mediaBox = pdPage.getMediaBox();
                float pageWidth = mediaBox.getWidth();
                float pageHeight = mediaBox.getHeight();

                // 1. Extract text elements with layout & formatting coordinates
                PageTextCaptureStripper stripper = new PageTextCaptureStripper(pageNum);
                stripper.setStartPage(pageNum);
                stripper.setEndPage(pageNum);
                stripper.getText(doc);
                List<PdfTextElement> textElements = stripper.getCapturedElements();
                totalCharacters += textElements.stream().mapToInt(e -> e.text().length()).sum();

                // 2. Extract hyperlink annotations
                List<PdfLinkElement> linkElements = extractLinks(pdPage, pageNum, pageHeight);

                // 3. Extract raster images
                List<PdfImageElement> imageElements = extractImages(pdPage, pageNum);

                pages.add(new PdfPage(pageNum, pageWidth, pageHeight, textElements, imageElements, linkElements));
            }

            boolean isScanned = totalCharacters < (20 * numPages);
            if (isScanned) {
                warnings.add("This PDF does not contain selectable text. OCR will be required to reconstruct it.");
            }

            log.info("Completed PDF analysis for: {}. Pages: {}, Total characters: {}, Scanned: {}",
                originalFilename, numPages, totalCharacters, isScanned);

            return new PdfAnalysisReport(pages, title, author, numPages, isScanned, warnings);
        }
    }

    private List<PdfLinkElement> extractLinks(PDPage page, int pageNum, float pageHeight) {
        List<PdfLinkElement> links = new ArrayList<>();
        try {
            List<PDAnnotation> annotations = page.getAnnotations();
            if (annotations == null) return links;

            for (PDAnnotation annotation : annotations) {
                if (annotation instanceof PDAnnotationLink link) {
                    PDAction action = link.getAction();
                    if (action instanceof PDActionURI uriAction) {
                        String rawUri = uriAction.getURI();
                        String sanitized = sanitizeUrl(rawUri);
                        if (sanitized != null) {
                            PDRectangle rect = link.getRectangle();
                            if (rect != null) {
                                // PDFBox annotation coordinates are measured from bottom-left
                                // Convert to top-left coordinate system matching TextPosition
                                float x = rect.getLowerLeftX();
                                float y = pageHeight - rect.getUpperRightY();
                                float w = rect.getWidth();
                                float h = rect.getHeight();
                                links.add(new PdfLinkElement(pageNum, "", sanitized, x, y, w, h));
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract link annotations on page {}: {}", pageNum, e.getMessage());
        }
        return links;
    }

    private List<PdfImageElement> extractImages(PDPage page, int pageNum) {
        List<PdfImageElement> images = new ArrayList<>();
        try {
            PDResources resources = page.getResources();
            if (resources == null) return images;

            for (COSName xName : resources.getXObjectNames()) {
                PDXObject xObject = resources.getXObject(xName);
                if (xObject instanceof PDImageXObject imageObj) {
                    try {
                        BufferedImage bImage = imageObj.getImage();
                        if (bImage != null) {
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            ImageIO.write(bImage, "png", baos);
                            byte[] imgBytes = baos.toByteArray();
                            String assetId = "img_" + UUID.randomUUID().toString().substring(0, 8);
                            images.add(new PdfImageElement(
                                pageNum,
                                0, 0, // Visual position within stream requires content stream tracing
                                imageObj.getWidth(),
                                imageObj.getHeight(),
                                assetId,
                                imgBytes,
                                "image/png"
                            ));
                        }
                    } catch (Exception imgErr) {
                        log.warn("Could not extract image '{}' on page {}: {}", xName.getName(), pageNum, imgErr.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to inspect resources on page {}: {}", pageNum, e.getMessage());
        }
        return images;
    }

    private String sanitizeUrl(String url) {
        if (url == null) return null;
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:")) {
            return trimmed;
        }
        return null;
    }

    /**
     * Specialized PDFTextStripper to capture word/fragment elements with accurate positions and styling.
     */
    private static class PageTextCaptureStripper extends PDFTextStripper {
        private final int pageNum;
        private final List<PdfTextElement> captured = new ArrayList<>();

        // Fragment accumulation buffer
        private final StringBuilder currentWord = new StringBuilder();
        private float wordX = 0;
        private float wordY = 0;
        private float wordWidth = 0;
        private float wordHeight = 0;
        private float wordFontSize = 10;
        private String wordFontName = "Helvetica";
        private boolean wordBold = false;
        private boolean wordItalic = false;

        public PageTextCaptureStripper(int pageNum) throws IOException {
            super();
            this.pageNum = pageNum;
            setSortByPosition(true);
        }

        public List<PdfTextElement> getCapturedElements() {
            flushWord();
            return captured;
        }

        @Override
        protected void processTextPosition(TextPosition text) {
            String ch = text.getUnicode();
            if (ch == null || ch.isEmpty()) return;

            PDFont font = text.getFont();
            String fontName = font != null ? font.getName() : "Helvetica";
            boolean isBold = detectBold(font, fontName);
            boolean isItalic = detectItalic(font, fontName);
            float fontSize = text.getFontSizeInPt();

            // Detect word breaks or style shifts
            if (ch.equals(" ") || ch.equals("\t") || ch.equals("\n") ||
                !isCompatibleWithCurrent(fontSize, fontName, isBold, isItalic, text.getYDirAdj())) {
                flushWord();
            }

            if (ch.equals(" ") || ch.equals("\t") || ch.equals("\n")) {
                return;
            }

            if (currentWord.isEmpty()) {
                wordX = text.getXDirAdj();
                wordY = text.getYDirAdj();
                wordWidth = text.getWidthDirAdj();
                wordHeight = text.getHeightDir();
                wordFontSize = fontSize;
                wordFontName = fontName;
                wordBold = isBold;
                wordItalic = isItalic;
            } else {
                wordWidth += text.getWidthDirAdj();
                wordHeight = Math.max(wordHeight, text.getHeightDir());
            }

            currentWord.append(ch);
        }

        private boolean isCompatibleWithCurrent(float fontSize, String fontName, boolean bold, boolean italic, float y) {
            if (currentWord.isEmpty()) return true;
            boolean styleMatch = Math.abs(fontSize - wordFontSize) < 0.5f &&
                                 bold == wordBold &&
                                 italic == wordItalic;
            boolean verticalMatch = Math.abs(y - wordY) < (wordFontSize * 0.4f);
            return styleMatch && verticalMatch;
        }

        private void flushWord() {
            if (!currentWord.isEmpty()) {
                captured.add(new PdfTextElement(
                    currentWord.toString(),
                    wordX,
                    wordY,
                    wordWidth,
                    wordHeight,
                    wordFontSize,
                    wordFontName,
                    wordBold,
                    wordItalic,
                    "#000000",
                    pageNum
                ));
                currentWord.setLength(0);
            }
        }

        private boolean detectBold(PDFont font, String fontName) {
            if (fontName != null) {
                String lower = fontName.toLowerCase();
                if (lower.contains("bold") || lower.contains("black") || lower.contains("heavy") || lower.contains("semibold")) {
                    return true;
                }
            }
            if (font != null) {
                PDFontDescriptor desc = font.getFontDescriptor();
                if (desc != null) {
                    return desc.isForceBold() || desc.getFontWeight() >= 600;
                }
            }
            return false;
        }

        private boolean detectItalic(PDFont font, String fontName) {
            if (fontName != null) {
                String lower = fontName.toLowerCase();
                if (lower.contains("italic") || lower.contains("oblique")) {
                    return true;
                }
            }
            if (font != null) {
                PDFontDescriptor desc = font.getFontDescriptor();
                if (desc != null) {
                    return desc.isItalic() || desc.getItalicAngle() != 0;
                }
            }
            return false;
        }
    }
}
