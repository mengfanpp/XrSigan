package com.appsbj.starter.storage.backend;

public record StorageResult(
        String storageType,
        String storedPath,
        String publicUrl,
        String contentType,
        long fileSize,
        String category
) {
}
