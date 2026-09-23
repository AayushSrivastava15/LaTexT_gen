package com.app.document.service;

import com.app.document.dto.DocumentCreateRequest;
import com.app.document.dto.DocumentSummaryDto;
import com.app.document.dto.DocumentUpdateRequest;
import com.app.document.model.*;
import com.app.document.repository.DocumentRepository;
import com.app.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;

    public DocumentServiceImpl(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Override
    public List<DocumentSummaryDto> getAllDocuments() {
        return documentRepository.findAll().stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());
    }

    @Override
    public CanonicalDocument getDocumentById(String id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with ID: " + id));
    }

    @Override
    public CanonicalDocument createDocument(DocumentCreateRequest request) {
        String templateId = request.templateId() != null ? request.templateId() : "blank";
        String title = request.title() != null && !request.title().isBlank()
                ? request.title()
                : "Untitled Document";

        String now = Instant.now().toString();
        String id = "doc_" + UUID.randomUUID().toString().substring(0, 8);

        CanonicalDocument doc = new CanonicalDocument();
        doc.setId(id);
        doc.setTitle(title);
        doc.setTemplateId(templateId);
        doc.setVersion(1);
        doc.setMetadata(new DocumentMetadata(
            "Current User", now, now, "Created from " + templateId, "draft", false, List.of()
        ));
        doc.setSettings(DocumentSettings.defaultSettings());

        // Default initial blocks
        List<DocumentBlock> blocks = new ArrayList<>();
        blocks.add(DocumentBlock.heading("h_1", 1, List.of(InlineSpan.of(title))));
        blocks.add(DocumentBlock.paragraph("p_1", "left", List.of(InlineSpan.of("Start typing your content here..."))));
        doc.setBlocks(blocks);

        return documentRepository.save(doc);
    }

    @Override
    public CanonicalDocument updateDocument(String id, DocumentUpdateRequest request) {
        CanonicalDocument existing = getDocumentById(id);

        if (request.title() != null && !request.title().isBlank()) {
            existing.setTitle(request.title());
        }

        if (request.blocks() != null) {
            existing.setBlocks(request.blocks());
        }

        if (request.settings() != null) {
            existing.setSettings(request.settings());
        }

        String now = Instant.now().toString();
        DocumentMetadata currentMeta = existing.getMetadata();
        existing.setMetadata(new DocumentMetadata(
            currentMeta != null ? currentMeta.author() : "Current User",
            currentMeta != null ? currentMeta.createdAt() : now,
            now,
            request.metadata() != null && request.metadata().description() != null ? request.metadata().description() : (currentMeta != null ? currentMeta.description() : ""),
            request.metadata() != null && request.metadata().status() != null ? request.metadata().status() : "draft",
            request.metadata() != null && request.metadata().favorite() != null ? request.metadata().favorite() : (currentMeta != null ? currentMeta.favorite() : false),
            request.metadata() != null && request.metadata().tags() != null ? request.metadata().tags() : (currentMeta != null ? currentMeta.tags() : List.of())
        ));

        existing.setVersion(existing.getVersion() != null ? existing.getVersion() + 1 : 1);

        return documentRepository.save(existing);
    }

    @Override
    public void deleteDocument(String id) {
        if (!documentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Cannot delete: Document not found with ID: " + id);
        }
        documentRepository.deleteById(id);
    }

    private DocumentSummaryDto toSummaryDto(CanonicalDocument doc) {
        String type = doc.getTemplateId() != null
                ? doc.getTemplateId().substring(0, 1).toUpperCase() + doc.getTemplateId().substring(1)
                : "Document";
        String status = (doc.getMetadata() != null && doc.getMetadata().status() != null)
                ? doc.getMetadata().status()
                : "draft";
        String updatedAt = (doc.getMetadata() != null && doc.getMetadata().updatedAt() != null)
                ? doc.getMetadata().updatedAt()
                : "Recently";
        String createdAt = (doc.getMetadata() != null && doc.getMetadata().createdAt() != null)
                ? doc.getMetadata().createdAt()
                : "Recently";
        boolean favorite = doc.getMetadata() != null && Boolean.TRUE.equals(doc.getMetadata().favorite());

        return new DocumentSummaryDto(
            doc.getId(),
            doc.getTitle(),
            type,
            doc.getTemplateId(),
            status,
            updatedAt,
            createdAt,
            favorite
        );
    }
}
