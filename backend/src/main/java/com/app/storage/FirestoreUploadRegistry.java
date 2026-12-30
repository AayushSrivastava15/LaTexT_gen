package com.app.storage;

import com.app.storage.model.UploadRecord;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

@Component
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
public class FirestoreUploadRegistry implements UploadRegistry {

    private static final String COLLECTION = "upload_records";
    private final Firestore firestore;

    public FirestoreUploadRegistry(Firestore firestore) {
        this.firestore = firestore;
    }

    @Override
    public void register(UploadRecord record) {
        try {
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("uploadId", record.uploadId());
            doc.put("ownerId", record.ownerId());
            doc.put("originalFilename", record.originalFilename());
            doc.put("storagePath", record.storagePath());
            doc.put("sizeBytes", record.sizeBytes());
            doc.put("mimeType", record.mimeType());
            doc.put("uploadedAt", record.createdAt() != null ? record.createdAt().toString() : Instant.now().toString());
            firestore.collection(COLLECTION).document(record.uploadId()).set(doc).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while registering upload in Firestore", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to register upload in Firestore", e);
        }
    }

    @Override
    public Optional<UploadRecord> findById(String uploadId) {
        if (uploadId == null || uploadId.isBlank()) {
            return Optional.empty();
        }
        try {
            DocumentSnapshot snap = firestore.collection(COLLECTION).document(uploadId).get().get();
            if (!snap.exists()) {
                return Optional.empty();
            }
            Long size = snap.getLong("sizeBytes");
            String uploadedAtStr = snap.getString("uploadedAt");
            Instant createdAt = uploadedAtStr != null ? Instant.parse(uploadedAtStr) : Instant.now();
            return Optional.of(new UploadRecord(
                    snap.getString("uploadId"),
                    snap.getString("ownerId"),
                    snap.getString("originalFilename"),
                    snap.getString("storagePath"),
                    size != null ? size : 0L,
                    snap.getString("mimeType"),
                    createdAt
            ));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while reading upload record from Firestore", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to read upload record from Firestore", e);
        }
    }

    @Override
    public Optional<UploadRecord> findByIdAndOwnerId(String uploadId, String ownerId) {
        if (ownerId == null || ownerId.isBlank()) {
            return Optional.empty();
        }
        Optional<UploadRecord> record = findById(uploadId);
        if (record.isEmpty() || !ownerId.equals(record.get().ownerId())) {
            return Optional.empty();
        }
        return record;
    }

    @Override
    public void remove(String uploadId) {
        try {
            firestore.collection(COLLECTION).document(uploadId).delete().get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while deleting upload record from Firestore", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to delete upload record from Firestore", e);
        }
    }
}
