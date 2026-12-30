package com.app.storage;

import com.app.security.PayloadEncryptionService;
import com.google.cloud.firestore.Blob;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.WriteBatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * Production 100% Cloud Firestore FileStorageService (Spark Free Tier compatible).
 * Splits binary PDFs into 512 KB chunks, encrypts each chunk with AES-256-GCM,
 * stores them under file_blobs/{sha256(path)}/chunks/{index}, and verifies SHA-256
 * integrity on every download.
 */
@Service
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
public class FirebaseStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FirebaseStorageService.class);
    private static final String COLLECTION = "file_blobs";
    private static final String CHUNKS_SUBCOLLECTION = "chunks";
    private static final int CHUNK_SIZE_BYTES = 512 * 1024; // 512 KB per chunk (well under Firestore 1 MiB doc limit)
    private static final int MAX_BATCH_OPS = 400;

    private final Firestore firestore;
    private final PayloadEncryptionService encryptionService;
    private final long maxFileBytes;

    public FirebaseStorageService(
            Firestore firestore,
            PayloadEncryptionService encryptionService,
            @Value("${app.firebase.max-firestore-file-mb:5}") long maxFileMb
    ) {
        this.firestore = firestore;
        this.encryptionService = encryptionService;
        this.maxFileBytes = Math.max(1L, maxFileMb) * 1024L * 1024L;
    }

    @Override
    public String uploadFile(String path, String contentType, InputStream inputStream, long sizeBytes) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Storage path cannot be empty");
        }

        byte[] rawBytes = readBounded(inputStream);
        if (rawBytes.length > maxFileBytes) {
            throw new IllegalArgumentException(
                    String.format("File exceeds maximum Firestore storage limit of %d MB", maxFileBytes / (1024 * 1024))
            );
        }

        String blobId = encryptionService.sha256Hex(path);
        String sha256 = encryptionService.sha256Hex(rawBytes);
        int chunkCount = rawBytes.length == 0 ? 0 : (int) Math.ceil((double) rawBytes.length / CHUNK_SIZE_BYTES);

        try {
            DocumentReference blobRef = firestore.collection(COLLECTION).document(blobId);

            // Clean up any previous chunks if overwriting
            deleteChunks(blobRef);

            WriteBatch batch = firestore.batch();
            int ops = 0;

            for (int i = 0; i < chunkCount; i++) {
                int start = i * CHUNK_SIZE_BYTES;
                int end = Math.min(rawBytes.length, start + CHUNK_SIZE_BYTES);
                byte[] plainChunk = Arrays.copyOfRange(rawBytes, start, end);
                byte[] encryptedChunk = encryptionService.encryptBytes(plainChunk);

                DocumentReference chunkRef = blobRef.collection(CHUNKS_SUBCOLLECTION).document(String.valueOf(i));
                Map<String, Object> chunkDoc = new LinkedHashMap<>();
                chunkDoc.put("index", i);
                chunkDoc.put("data", Blob.fromBytes(encryptedChunk));
                batch.set(chunkRef, chunkDoc);
                ops++;

                if (ops >= MAX_BATCH_OPS) {
                    batch.commit().get();
                    batch = firestore.batch();
                    ops = 0;
                }
            }

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("path", path);
            meta.put("contentType", contentType != null ? contentType : "application/octet-stream");
            meta.put("sizeBytes", rawBytes.length);
            meta.put("chunkCount", chunkCount);
            meta.put("sha256", sha256);
            meta.put("encrypted", true);
            meta.put("encVersion", 1);
            meta.put("updatedAt", Instant.now().toString());
            batch.set(blobRef, meta);

            batch.commit().get();
            log.info("Stored AES-256-GCM encrypted blob [{}] ({} bytes, {} chunks) in Cloud Firestore",
                    path, rawBytes.length, chunkCount);
            return getFileUrl(path);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while storing file in Firestore: " + path, e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to store file in Firestore: " + path, e);
        }
    }

    @Override
    public byte[] downloadFile(String path) {
        if (path == null || path.isBlank()) {
            return new byte[0];
        }
        String blobId = encryptionService.sha256Hex(path);

        try {
            DocumentReference blobRef = firestore.collection(COLLECTION).document(blobId);
            DocumentSnapshot metaSnap = blobRef.get().get();
            if (!metaSnap.exists()) {
                log.warn("Encrypted blob not found in Firestore for path: {}", path);
                return new byte[0];
            }

            Long chunkCountLong = metaSnap.getLong("chunkCount");
            int chunkCount = chunkCountLong != null ? chunkCountLong.intValue() : 0;
            String expectedSha256 = metaSnap.getString("sha256");

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            for (int i = 0; i < chunkCount; i++) {
                DocumentSnapshot chunkSnap = blobRef.collection(CHUNKS_SUBCOLLECTION)
                        .document(String.valueOf(i))
                        .get()
                        .get();
                if (!chunkSnap.exists()) {
                    throw new SecurityException("Missing encrypted chunk " + i + " for blob: " + path);
                }
                Blob blob = chunkSnap.getBlob("data");
                if (blob == null) {
                    throw new SecurityException("Corrupted encrypted chunk " + i + " for blob: " + path);
                }
                byte[] decryptedChunk = encryptionService.decryptBytes(blob.toBytes());
                output.writeBytes(decryptedChunk);
            }

            byte[] reassembled = output.toByteArray();
            if (expectedSha256 != null && !expectedSha256.isBlank()) {
                String actualSha256 = encryptionService.sha256Hex(reassembled);
                if (!expectedSha256.equalsIgnoreCase(actualSha256)) {
                    throw new SecurityException("SHA-256 integrity verification failed for stored file: " + path);
                }
            }
            return reassembled;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while downloading file from Firestore: " + path, e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to download file from Firestore: " + path, e);
        }
    }

    @Override
    public String getFileUrl(String path) {
        return "/api/storage/" + path;
    }

    @Override
    public void deleteFile(String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        String blobId = encryptionService.sha256Hex(path);
        try {
            DocumentReference blobRef = firestore.collection(COLLECTION).document(blobId);
            deleteChunks(blobRef);
            blobRef.delete().get();
            log.info("Deleted encrypted blob [{}] from Cloud Firestore", path);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while deleting blob from Firestore: " + path, e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to delete blob from Firestore: " + path, e);
        }
    }

    @Override
    public boolean fileExists(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        String blobId = encryptionService.sha256Hex(path);
        try {
            return firestore.collection(COLLECTION).document(blobId).get().get().exists();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while checking blob existence in Firestore: " + path, e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to check blob existence in Firestore: " + path, e);
        }
    }

    private void deleteChunks(DocumentReference blobRef) throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> existingChunks = blobRef.collection(CHUNKS_SUBCOLLECTION).get().get().getDocuments();
        if (existingChunks.isEmpty()) {
            return;
        }
        WriteBatch batch = firestore.batch();
        int ops = 0;
        for (QueryDocumentSnapshot chunk : existingChunks) {
            batch.delete(chunk.getReference());
            ops++;
            if (ops >= MAX_BATCH_OPS) {
                batch.commit().get();
                batch = firestore.batch();
                ops = 0;
            }
        }
        if (ops > 0) {
            batch.commit().get();
        }
    }

    private byte[] readBounded(InputStream inputStream) {
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] data = new byte[8192];
            long total = 0;
            int nRead;
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                total += nRead;
                if (total > maxFileBytes) {
                    throw new IllegalArgumentException(
                            String.format("File exceeds maximum Firestore storage limit of %d MB", maxFileBytes / (1024 * 1024))
                    );
                }
                buffer.write(data, 0, nRead);
            }
            return buffer.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to read upload stream", e);
        }
    }
}
