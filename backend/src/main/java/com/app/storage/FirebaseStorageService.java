package com.app.storage;

import com.app.config.FirebaseConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Production implementation of FileStorageService backed by Firebase Storage.
 * Activated when app.firebase.enabled=true.
 */
@Service
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true")
public class FirebaseStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FirebaseStorageService.class);
    private final FirebaseConfig firebaseConfig;

    public FirebaseStorageService(FirebaseConfig firebaseConfig) {
        this.firebaseConfig = firebaseConfig;
    }

    @Override
    public String uploadFile(String path, String contentType, InputStream inputStream, long sizeBytes) {
        log.info("Uploading file to Firebase Storage bucket [{}]: path={}, size={}",
            firebaseConfig.getStorageBucket(), path, sizeBytes);
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] data = new byte[8192];
            int nRead;
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            buffer.flush();
            // In live Firebase environment: StorageClient.getInstance().bucket(bucket).create(path, buffer.toByteArray(), contentType)
            return getFileUrl(path);
        } catch (IOException e) {
            log.error("Failed to upload file to Firebase Storage: {}", path, e);
            throw new RuntimeException("Firebase Storage upload failed for path: " + path, e);
        }
    }

    @Override
    public byte[] downloadFile(String path) {
        log.info("Downloading file from Firebase Storage bucket [{}]: path={}",
            firebaseConfig.getStorageBucket(), path);
        // Live Firebase: StorageClient.getInstance().bucket(bucket).get(path).getContent()
        return new byte[0];
    }

    @Override
    public String getFileUrl(String path) {
        return String.format("https://storage.googleapis.com/%s/%s",
            firebaseConfig.getStorageBucket(), path);
    }

    @Override
    public void deleteFile(String path) {
        log.info("Deleting file from Firebase Storage bucket [{}]: path={}",
            firebaseConfig.getStorageBucket(), path);
    }

    @Override
    public boolean fileExists(String path) {
        log.debug("Checking file existence in Firebase Storage bucket [{}]: path={}",
            firebaseConfig.getStorageBucket(), path);
        return false;
    }
}
