package com.app.document.model;

import java.util.ArrayList;
import java.util.List;

public class CanonicalDocument {
    private String id;
    private String ownerId;
    private String title;
    private String templateId;
    private Integer version;
    private DocumentMetadata metadata;
    private DocumentSettings settings;
    private List<DocumentBlock> blocks = new ArrayList<>();
    private List<DocumentAsset> assets = new ArrayList<>();

    public CanonicalDocument() {}

    public CanonicalDocument(String id, String title, String templateId, Integer version,
                             DocumentMetadata metadata, DocumentSettings settings,
                             List<DocumentBlock> blocks, List<DocumentAsset> assets) {
        this.id = id;
        this.title = title;
        this.templateId = templateId;
        this.version = version;
        this.metadata = metadata;
        this.settings = settings;
        this.blocks = blocks != null ? blocks : new ArrayList<>();
        this.assets = assets != null ? assets : new ArrayList<>();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public DocumentMetadata getMetadata() { return metadata; }
    public void setMetadata(DocumentMetadata metadata) { this.metadata = metadata; }

    public DocumentSettings getSettings() { return settings; }
    public void setSettings(DocumentSettings settings) { this.settings = settings; }

    public List<DocumentBlock> getBlocks() { return blocks; }
    public void setBlocks(List<DocumentBlock> blocks) { this.blocks = blocks; }

    public List<DocumentAsset> getAssets() { return assets; }
    public void setAssets(List<DocumentAsset> assets) { this.assets = assets; }
}
