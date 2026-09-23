package com.app.document.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class DocumentBlock {
    private String id;
    private BlockType type;
    private Integer level;
    private String align;
    private Boolean ordered;
    private List<InlineSpan> content;
    private List<ListItem> items;
    private String rawLatex;
    private String displayMode;
    private String code;
    private String language;
    private String assetId;
    private String url;
    private String altText;
    private Float width;
    private Float height;
    private String caption;

    public DocumentBlock() {}

    public DocumentBlock(String id, BlockType type) {
        this.id = id;
        this.type = type;
    }

    public static DocumentBlock image(String id, String assetId, String url, String altText, Float width, Float height) {
        DocumentBlock block = new DocumentBlock(id, BlockType.IMAGE);
        block.setAssetId(assetId);
        block.setUrl(url);
        block.setAltText(altText);
        block.setWidth(width);
        block.setHeight(height);
        return block;
    }

    public static DocumentBlock pageBreak(String id) {
        return new DocumentBlock(id, BlockType.PAGE_BREAK);
    }

    public static DocumentBlock heading(String id, int level, List<InlineSpan> content) {
        DocumentBlock block = new DocumentBlock(id, BlockType.HEADING);
        block.setLevel(level);
        block.setContent(content);
        return block;
    }

    public static DocumentBlock paragraph(String id, String align, List<InlineSpan> content) {
        DocumentBlock block = new DocumentBlock(id, BlockType.PARAGRAPH);
        block.setAlign(align);
        block.setContent(content);
        return block;
    }

    public static DocumentBlock list(String id, boolean ordered, List<ListItem> items) {
        DocumentBlock block = new DocumentBlock(id, ordered ? BlockType.ORDERED_LIST : BlockType.BULLET_LIST);
        block.setOrdered(ordered);
        block.setItems(items);
        return block;
    }

    public static DocumentBlock bulletList(String id, List<ListItem> items) {
        DocumentBlock block = new DocumentBlock(id, BlockType.BULLET_LIST);
        block.setOrdered(false);
        block.setItems(items);
        return block;
    }

    public static DocumentBlock orderedList(String id, List<ListItem> items) {
        DocumentBlock block = new DocumentBlock(id, BlockType.ORDERED_LIST);
        block.setOrdered(true);
        block.setItems(items);
        return block;
    }

    public static DocumentBlock quote(String id, List<InlineSpan> content) {
        DocumentBlock block = new DocumentBlock(id, BlockType.QUOTE);
        block.setContent(content);
        return block;
    }

    public static DocumentBlock divider(String id) {
        return new DocumentBlock(id, BlockType.DIVIDER);
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public BlockType getType() { return type; }
    public void setType(BlockType type) { this.type = type; }

    public Integer getLevel() { return level; }
    public void setLevel(Integer level) { this.level = level; }

    public String getAlign() { return align; }
    public void setAlign(String align) { this.align = align; }

    public Boolean getOrdered() { return ordered; }
    public void setOrdered(Boolean ordered) { this.ordered = ordered; }

    public List<InlineSpan> getContent() { return content; }
    public void setContent(List<InlineSpan> content) { this.content = content; }

    public List<ListItem> getItems() { return items; }
    public void setItems(List<ListItem> items) { this.items = items; }

    public String getRawLatex() { return rawLatex; }
    public void setRawLatex(String rawLatex) { this.rawLatex = rawLatex; }

    public String getDisplayMode() { return displayMode; }
    public void setDisplayMode(String displayMode) { this.displayMode = displayMode; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getAltText() { return altText; }
    public void setAltText(String altText) { this.altText = altText; }

    public Float getWidth() { return width; }
    public void setWidth(Float width) { this.width = width; }

    public Float getHeight() { return height; }
    public void setHeight(Float height) { this.height = height; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
}
