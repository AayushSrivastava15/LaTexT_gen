package com.app.document.repository;

import com.app.document.model.CanonicalDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    List<CanonicalDocument> findAll();
    Optional<CanonicalDocument> findById(String id);
    CanonicalDocument save(CanonicalDocument document);
    void deleteById(String id);
    boolean existsById(String id);
}
