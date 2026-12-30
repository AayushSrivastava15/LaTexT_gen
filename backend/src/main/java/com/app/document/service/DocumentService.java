package com.app.document.service;

import com.app.document.dto.DocumentCreateRequest;
import com.app.document.dto.DocumentSummaryDto;
import com.app.document.dto.DocumentUpdateRequest;
import com.app.document.model.CanonicalDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentService {
    List<DocumentSummaryDto> getAllDocuments();
    CanonicalDocument getDocumentById(String id);
    Optional<CanonicalDocument> findOwnedOrThrowIfForeign(String id);
    CanonicalDocument createDocument(DocumentCreateRequest request);
    CanonicalDocument updateDocument(String id, DocumentUpdateRequest request);
    void deleteDocument(String id);
}
