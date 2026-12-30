package com.app.document.repository;

import com.app.document.model.CanonicalDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    List<CanonicalDocument> findAll();
    List<CanonicalDocument> findAllByOwnerId(String ownerId);
    Optional<CanonicalDocument> findById(String id);
    Optional<CanonicalDocument> findByIdAndOwnerId(String id, String ownerId);
    CanonicalDocument save(CanonicalDocument document);
    void deleteById(String id);
    boolean deleteByIdAndOwnerId(String id, String ownerId);
    boolean existsById(String id);
    boolean existsByIdAndOwnerId(String id, String ownerId);
}
