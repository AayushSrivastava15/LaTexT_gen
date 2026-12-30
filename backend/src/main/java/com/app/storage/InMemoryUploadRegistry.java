package com.app.storage;

import com.app.storage.model.UploadRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryUploadRegistry implements UploadRegistry {

    private final ConcurrentHashMap<String, UploadRecord> registry = new ConcurrentHashMap<>();

    @Override
    public void register(UploadRecord record) {
        registry.put(record.uploadId(), record);
    }

    @Override
    public Optional<UploadRecord> findById(String uploadId) {
        return Optional.ofNullable(registry.get(uploadId));
    }

    @Override
    public Optional<UploadRecord> findByIdAndOwnerId(String uploadId, String ownerId) {
        if (uploadId == null || ownerId == null || ownerId.isBlank()) {
            return Optional.empty();
        }
        UploadRecord record = registry.get(uploadId);
        if (record == null || !ownerId.equals(record.ownerId())) {
            return Optional.empty();
        }
        return Optional.of(record);
    }

    @Override
    public void remove(String uploadId) {
        registry.remove(uploadId);
    }
}
