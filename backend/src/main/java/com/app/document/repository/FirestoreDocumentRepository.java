package com.app.document.repository;

import com.app.document.model.CanonicalDocument;
import com.app.document.model.DocumentAsset;
import com.app.document.model.DocumentBlock;
import com.app.document.model.DocumentMetadata;
import com.app.document.model.DocumentSettings;
import com.app.security.PayloadEncryptionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ExecutionException;

/**
 * Production Cloud Firestore implementation of DocumentRepository.
 * Encrypts full CanonicalDocument payload (blocks, assets, settings, metadata)
 * with AES-256-GCM before persisting to Firestore.
 */
@Repository
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
public class FirestoreDocumentRepository implements DocumentRepository {

    private static final Logger log = LoggerFactory.getLogger(FirestoreDocumentRepository.class);
    private static final String COLLECTION = "documents";
    private static final int MAX_ENCRYPTED_PAYLOAD_CHARS = 900_000;
    private static final Set<String> ALLOWED_STATUSES = Set.of("draft", "compiled", "compiling", "error", "archived");

    private final Firestore firestore;
    private final ObjectMapper objectMapper;
    private final PayloadEncryptionService encryptionService;

    public FirestoreDocumentRepository(
            Firestore firestore,
            ObjectMapper objectMapper,
            PayloadEncryptionService encryptionService
    ) {
        this.firestore = firestore;
        this.objectMapper = objectMapper;
        this.encryptionService = encryptionService;
    }

    private record EncryptedDocumentBody(
            DocumentMetadata metadata,
            DocumentSettings settings,
            List<DocumentBlock> blocks,
            List<DocumentAsset> assets
    ) {}

    @Override
    public List<CanonicalDocument> findAll() {
        try {
            List<QueryDocumentSnapshot> docs = firestore.collection(COLLECTION).get().get().getDocuments();
            List<CanonicalDocument> result = new ArrayList<>();
            for (QueryDocumentSnapshot snap : docs) {
                CanonicalDocument doc = fromSnapshot(snap);
                if (doc != null) result.add(doc);
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while querying Firestore documents", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to query Firestore documents", e);
        }
    }

    @Override
    public List<CanonicalDocument> findAllByOwnerId(String ownerId) {
        if (ownerId == null || ownerId.isBlank()) {
            return Collections.emptyList();
        }
        try {
            List<QueryDocumentSnapshot> docs = firestore.collection(COLLECTION)
                    .whereEqualTo("ownerId", ownerId)
                    .get()
                    .get()
                    .getDocuments();
            List<CanonicalDocument> result = new ArrayList<>();
            for (QueryDocumentSnapshot snap : docs) {
                CanonicalDocument doc = fromSnapshot(snap);
                if (doc != null) {
                    result.add(doc);
                }
            }
            result.sort(Comparator.comparing(
                    d -> d.getMetadata() != null && d.getMetadata().updatedAt() != null
                            ? d.getMetadata().updatedAt() : "",
                    Comparator.reverseOrder()
            ));
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while querying owner documents in Firestore", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to query owner documents in Firestore", e);
        }
    }

    @Override
    public Optional<CanonicalDocument> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        try {
            DocumentSnapshot snap = firestore.collection(COLLECTION).document(id).get().get();
            if (!snap.exists()) {
                return Optional.empty();
            }
            return Optional.ofNullable(fromSnapshot(snap));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while reading Firestore document: " + id, e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to read Firestore document: " + id, e);
        }
    }

    @Override
    public Optional<CanonicalDocument> findByIdAndOwnerId(String id, String ownerId) {
        if (id == null || id.isBlank() || ownerId == null || ownerId.isBlank()) {
            return Optional.empty();
        }
        Optional<CanonicalDocument> docOpt = findById(id);
        if (docOpt.isEmpty() || !ownerId.equals(docOpt.get().getOwnerId())) {
            return Optional.empty();
        }
        return docOpt;
    }

    @Override
    public CanonicalDocument save(CanonicalDocument document) {
        if (document.getId() == null || document.getId().isBlank()) {
            document.setId("doc_" + UUID.randomUUID().toString().substring(0, 8));
        }
        if (document.getOwnerId() == null || document.getOwnerId().isBlank()) {
            throw new IllegalArgumentException("Document ownerId is required for Firestore persistence");
        }

        String now = Instant.now().toString();
        String createdAt = document.getMetadata() != null && document.getMetadata().createdAt() != null
                ? document.getMetadata().createdAt() : now;
        String updatedAt = document.getMetadata() != null && document.getMetadata().updatedAt() != null
                ? document.getMetadata().updatedAt() : now;
        String rawStatus = document.getMetadata() != null && document.getMetadata().status() != null
                ? document.getMetadata().status().toLowerCase() : "draft";
        String status = ALLOWED_STATUSES.contains(rawStatus) ? rawStatus : "draft";
        boolean favorite = document.getMetadata() != null && Boolean.TRUE.equals(document.getMetadata().favorite());
        String templateId = document.getTemplateId() != null && !document.getTemplateId().isBlank()
                ? document.getTemplateId() : "blank";
        int version = document.getVersion() != null && document.getVersion() >= 1 ? document.getVersion() : 1;

        try {
            EncryptedDocumentBody body = new EncryptedDocumentBody(
                    document.getMetadata(),
                    document.getSettings(),
                    document.getBlocks(),
                    document.getAssets()
            );
            String bodyJson = objectMapper.writeValueAsString(body);
            String encryptedPayload = encryptionService.encryptText(bodyJson);
            if (encryptedPayload.length() > MAX_ENCRYPTED_PAYLOAD_CHARS) {
                throw new IllegalArgumentException("Document exceeds maximum allowed Firestore encrypted payload size");
            }

            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("id", document.getId());
            fields.put("ownerId", document.getOwnerId());
            fields.put("title", document.getTitle() != null && !document.getTitle().isBlank() ? document.getTitle() : "Untitled Document");
            fields.put("templateId", templateId.length() > 64 ? templateId.substring(0, 64) : templateId);
            fields.put("version", version);
            fields.put("status", status);
            fields.put("favorite", favorite);
            fields.put("createdAt", createdAt);
            fields.put("updatedAt", updatedAt);
            fields.put("encVersion", 1);
            fields.put("encryptedPayload", encryptedPayload);

            DocumentReference docRef = firestore.collection(COLLECTION).document(document.getId());
            docRef.set(fields).get();
            log.debug("Saved encrypted document [{}] to Firestore for owner [{}]", document.getId(), document.getOwnerId());
            return document;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize CanonicalDocument for Firestore", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while saving document to Firestore: " + document.getId(), e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to save document to Firestore: " + document.getId(), e);
        }
    }

    @Override
    public void deleteById(String id) {
        try {
            firestore.collection(COLLECTION).document(id).delete().get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while deleting document from Firestore: " + id, e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to delete document from Firestore: " + id, e);
        }
    }

    @Override
    public boolean deleteByIdAndOwnerId(String id, String ownerId) {
        if (findByIdAndOwnerId(id, ownerId).isEmpty()) {
            return false;
        }
        deleteById(id);
        return true;
    }

    @Override
    public boolean existsById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try {
            return firestore.collection(COLLECTION).document(id).get().get().exists();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while checking Firestore document existence", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to check Firestore document existence", e);
        }
    }

    @Override
    public boolean existsByIdAndOwnerId(String id, String ownerId) {
        return findByIdAndOwnerId(id, ownerId).isPresent();
    }

    private CanonicalDocument fromSnapshot(DocumentSnapshot snap) {
        String encryptedPayload = snap.getString("encryptedPayload");
        if (encryptedPayload == null || encryptedPayload.isBlank()) {
            log.warn("Firestore document [{}] missing encryptedPayload; skipping.", snap.getId());
            return null;
        }

        String decryptedJson = encryptionService.decryptText(encryptedPayload);
        try {
            EncryptedDocumentBody body = objectMapper.readValue(decryptedJson, EncryptedDocumentBody.class);
            CanonicalDocument doc = new CanonicalDocument();
            doc.setId(snap.getString("id") != null ? snap.getString("id") : snap.getId());
            doc.setOwnerId(snap.getString("ownerId"));
            doc.setTitle(snap.getString("title"));
            doc.setTemplateId(snap.getString("templateId"));
            Long versionLong = snap.getLong("version");
            doc.setVersion(versionLong != null ? versionLong.intValue() : 1);
            doc.setMetadata(body.metadata());
            doc.setSettings(body.settings() != null ? body.settings() : DocumentSettings.defaultSettings());
            doc.setBlocks(body.blocks() != null ? body.blocks() : new ArrayList<>());
            doc.setAssets(body.assets() != null ? body.assets() : new ArrayList<>());
            return doc;
        } catch (JsonProcessingException e) {
            throw new SecurityException("Failed to deserialize decrypted Firestore document: " + snap.getId(), e);
        }
    }
}
