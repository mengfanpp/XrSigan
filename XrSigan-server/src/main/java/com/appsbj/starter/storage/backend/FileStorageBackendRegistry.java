package com.appsbj.starter.storage.backend;

import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.storage.entity.StoredFile;

public interface FileStorageBackendRegistry {

    /** 新上传使用的默认后端 */
    FileStorageBackend defaultBackend();

    /** 按台账 storageType 选择后端（支持本地 / OSS 混存） */
    FileStorageBackend require(String storageType);

    default FileStorageBackend require(StoredFile file) {
        if (file == null || file.getStorageType() == null || file.getStorageType().isBlank()) {
            throw ValidationException.format("文件存储类型无效");
        }
        return require(file.getStorageType());
    }

    boolean isAliyunAvailable();
}
