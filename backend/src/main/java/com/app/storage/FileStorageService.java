package com.app.storage;

import java.io.InputStream;

public interface FileStorageService {
    String uploadFile(String path, String contentType, InputStream inputStream, long sizeBytes);
    byte[] downloadFile(String path);
    String getFileUrl(String path);
    void deleteFile(String path);
    boolean fileExists(String path);
}
