package com.app.storage;

import com.app.storage.model.UploadRecord;

import java.util.Optional;

public interface UploadRegistry {
    void register(UploadRecord record);
    Optional<UploadRecord> findById(String uploadId);
    Optional<UploadRecord> findByIdAndOwnerId(String uploadId, String ownerId);
    void remove(String uploadId);
}
