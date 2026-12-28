package com.appsbj.sigan.storage.backend;

public record StorageResult(
        String storageType,
        String storedPath,
        String publicUrl,
        String contentType,
        long fileSize,
        String category
) {
}
