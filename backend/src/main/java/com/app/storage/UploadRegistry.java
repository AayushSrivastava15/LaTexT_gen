package com.app.storage;

import com.app.storage.model.UploadRecord;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UploadRegistry {

    private final ConcurrentHashMap<String, UploadRecord> registry = new ConcurrentHashMap<>();

    public void register(UploadRecord record) {
        registry.put(record.uploadId(), record);
    }

    public Optional<UploadRecord> findById(String uploadId) {
        return Optional.ofNullable(registry.get(uploadId));
    }

    public void remove(String uploadId) {
        registry.remove(uploadId);
    }
}
