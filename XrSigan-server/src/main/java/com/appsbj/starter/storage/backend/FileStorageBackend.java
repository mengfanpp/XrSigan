package com.appsbj.starter.storage.backend;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageBackend {

    String storageType();

    StorageResult store(MultipartFile file, String bizModule);

    void delete(String storedPath);
}
