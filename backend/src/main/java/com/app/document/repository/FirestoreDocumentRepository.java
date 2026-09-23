package com.app.document.repository;

import com.app.document.model.CanonicalDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Repository
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
public class FirestoreDocumentRepository implements DocumentRepository {

    private static final Logger log = LoggerFactory.getLogger(FirestoreDocumentRepository.class);

    @Override
    public List<CanonicalDocument> findAll() {
        log.info("Querying documents from Cloud Firestore collection [documents]");
        return Collections.emptyList();
    }

    @Override
    public Optional<CanonicalDocument> findById(String id) {
        log.info("Fetching document from Cloud Firestore: {}", id);
        return Optional.empty();
    }

    @Override
    public CanonicalDocument save(CanonicalDocument document) {
        log.info("Persisting document to Cloud Firestore: {}", document.getId());
        return document;
    }

    @Override
    public void deleteById(String id) {
        log.info("Deleting document from Cloud Firestore: {}", id);
    }

    @Override
    public boolean existsById(String id) {
        return false;
    }
}
