package com.app.document.service;

import com.app.document.dto.DocumentCreateRequest;
import com.app.document.dto.DocumentSummaryDto;
import com.app.document.dto.DocumentUpdateRequest;
import com.app.document.model.*;
import com.app.document.repository.DocumentRepository;
import com.app.exception.ResourceNotFoundException;
import com.app.security.SecurityAuditService;
import com.app.security.SecurityUtils;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final SecurityAuditService auditService;

    public DocumentServiceImpl(DocumentRepository documentRepository, SecurityAuditService auditService) {
        this.documentRepository = documentRepository;
        this.auditService = auditService;
    }

    @Override
    public List<DocumentSummaryDto> getAllDocuments() {
        String ownerId = SecurityUtils.getCurrentUserId();
        return documentRepository.findAllByOwnerId(ownerId).stream()
                .map(this::toSummaryDto)
                .collect(Collectors.toList());
    }

    @Override
    public CanonicalDocument getDocumentById(String id) {
        String ownerId = SecurityUtils.getCurrentUserId();
        return documentRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> {
                    auditService.logEvent(ownerId, "DOCUMENT_ACCESS_DENIED", id, "NOT_FOUND_OR_FORBIDDEN");
                    return new ResourceNotFoundException("Document not found with ID: " + id);
                });
    }

    @Override
    public Optional<CanonicalDocument> findOwnedOrThrowIfForeign(String id) {
        String ownerId = SecurityUtils.getCurrentUserId();
        Optional<CanonicalDocument> existingOpt = documentRepository.findById(id);
        if (existingOpt.isEmpty()) {
            return Optional.empty();
        }
        CanonicalDocument existing = existingOpt.get();
        if (!ownerId.equals(existing.getOwnerId())) {
            auditService.logEvent(ownerId, "DOCUMENT_ACCESS_DENIED", id, "FORBIDDEN");
            throw new ResourceNotFoundException("Document not found with ID: " + id);
        }
        return Optional.of(existing);
    }

    @Override
    public CanonicalDocument createDocument(DocumentCreateRequest request) {
        String ownerId = SecurityUtils.getCurrentUserId();
        String templateId = request.templateId() != null && !request.templateId().isBlank()
                ? request.templateId() : "blank";
        String title = request.title() != null && !request.title().isBlank()
                ? request.title()
                : "Untitled Document";

        String now = Instant.now().toString();
        String id = "doc_" + UUID.randomUUID().toString().substring(0, 8);

        CanonicalDocument doc = new CanonicalDocument();
        doc.setId(id);
        doc.setOwnerId(ownerId);
        doc.setTitle(title);
        doc.setTemplateId(templateId);
        doc.setVersion(1);
        doc.setMetadata(new DocumentMetadata(
            ownerId, now, now, "Created from " + templateId, "draft", false, List.of()
        ));
        doc.setSettings(DocumentSettings.defaultSettings());

        List<DocumentBlock> blocks = new ArrayList<>();
        blocks.add(DocumentBlock.heading("h_1", 1, List.of(InlineSpan.of(title))));
        blocks.add(DocumentBlock.paragraph("p_1", "left", List.of(InlineSpan.of("Start typing your content here..."))));
        doc.setBlocks(blocks);

        CanonicalDocument saved = documentRepository.save(doc);
        auditService.logEvent(ownerId, "DOCUMENT_CREATE", saved.getId(), "SUCCESS");
        return saved;
    }

    @Override
    public CanonicalDocument updateDocument(String id, DocumentUpdateRequest request) {
        String ownerId = SecurityUtils.getCurrentUserId();
        Optional<CanonicalDocument> existingOpt = findOwnedOrThrowIfForeign(id);

        String now = Instant.now().toString();
        boolean isNewDraft = existingOpt.isEmpty();
        CanonicalDocument doc;
        if (isNewDraft) {
            doc = new CanonicalDocument();
            doc.setId(id);
            doc.setOwnerId(ownerId);
            doc.setTemplateId("blank");
            doc.setVersion(1);
            doc.setTitle(request.title() != null && !request.title().isBlank() ? request.title() : "Untitled Document");
            doc.setBlocks(request.blocks() != null ? request.blocks() : new ArrayList<>());
            doc.setSettings(request.settings() != null ? request.settings() : DocumentSettings.defaultSettings());
            doc.setMetadata(new DocumentMetadata(
                ownerId,
                now,
                now,
                request.metadata() != null && request.metadata().description() != null ? request.metadata().description() : "",
                request.metadata() != null && request.metadata().status() != null ? request.metadata().status() : "draft",
                request.metadata() != null && Boolean.TRUE.equals(request.metadata().favorite()),
                request.metadata() != null && request.metadata().tags() != null ? request.metadata().tags() : List.of()
            ));
        } else {
            doc = existingOpt.get();
            if (request.title() != null && !request.title().isBlank()) {
                doc.setTitle(request.title());
            }
            if (request.blocks() != null) {
                doc.setBlocks(request.blocks());
            }
            if (request.settings() != null) {
                doc.setSettings(request.settings());
            }
            DocumentMetadata currentMeta = doc.getMetadata();
            doc.setMetadata(new DocumentMetadata(
                currentMeta != null ? currentMeta.author() : ownerId,
                currentMeta != null ? currentMeta.createdAt() : now,
                now,
                request.metadata() != null && request.metadata().description() != null
                        ? request.metadata().description()
                        : (currentMeta != null ? currentMeta.description() : ""),
                request.metadata() != null && request.metadata().status() != null
                        ? request.metadata().status()
                        : "draft",
                request.metadata() != null && request.metadata().favorite() != null
                        ? request.metadata().favorite()
                        : (currentMeta != null ? currentMeta.favorite() : false),
                request.metadata() != null && request.metadata().tags() != null
                        ? request.metadata().tags()
                        : (currentMeta != null ? currentMeta.tags() : List.of())
            ));
            doc.setVersion(doc.getVersion() != null ? doc.getVersion() + 1 : 1);
            doc.setOwnerId(ownerId);
        }

        CanonicalDocument saved = documentRepository.save(doc);
        auditService.logEvent(ownerId, isNewDraft ? "DOCUMENT_CREATE" : "DOCUMENT_UPDATE", saved.getId(), "SUCCESS");
        return saved;
    }

    @Override
    public void deleteDocument(String id) {
        String ownerId = SecurityUtils.getCurrentUserId();
        boolean deleted = documentRepository.deleteByIdAndOwnerId(id, ownerId);
        if (!deleted) {
            auditService.logEvent(ownerId, "DOCUMENT_DELETE_DENIED", id, "NOT_FOUND_OR_FORBIDDEN");
            throw new ResourceNotFoundException("Cannot delete: Document not found with ID: " + id);
        }
        auditService.logEvent(ownerId, "DOCUMENT_DELETE", id, "SUCCESS");
    }

    private DocumentSummaryDto toSummaryDto(CanonicalDocument doc) {
        String type = doc.getTemplateId() != null && !doc.getTemplateId().isBlank()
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
