package com.app.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ConcurrentHashMap;

@Service
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryFileStorageService.class);
    private final ConcurrentHashMap<String, byte[]> storage = new ConcurrentHashMap<>();

    @Override
    public String uploadFile(String path, String contentType, InputStream inputStream, long sizeBytes) {
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] data = new byte[8192];
            int nRead;
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            buffer.flush();
            byte[] bytes = buffer.toByteArray();
            storage.put(path, bytes);
            log.info("Stored file at [{}], size: {} bytes, content-type: {}", path, bytes.length, contentType);
            return getFileUrl(path);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read input stream for path: " + path, e);
        }
    }

    @Override
    public byte[] downloadFile(String path) {
        byte[] data = storage.get(path);
        if (data == null) {
            log.warn("File not found in memory storage at: {}", path);
            return new byte[0];
        }
        return data;
    }

    @Override
    public String getFileUrl(String path) {
        return "/api/storage/" + path;
    }

    @Override
    public void deleteFile(String path) {
        storage.remove(path);
        log.info("Deleted file at: {}", path);
    }

    @Override
    public boolean fileExists(String path) {
        return storage.containsKey(path);
    }
}
