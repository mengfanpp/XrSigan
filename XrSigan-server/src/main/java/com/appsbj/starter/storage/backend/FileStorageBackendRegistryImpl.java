package com.appsbj.starter.storage.backend;

import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.storage.backend.aliyun.AliyunOssFileStorageBackend;
import com.appsbj.starter.storage.backend.local.LocalFileStorageBackend;
import com.appsbj.starter.storage.config.UploadProperties;
import com.appsbj.starter.storage.entity.StoredFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class FileStorageBackendRegistryImpl implements FileStorageBackendRegistry {

    private final LocalFileStorageBackend localBackend;
    private final UploadProperties uploadProperties;
    private final AliyunOssFileStorageBackend aliyunBackend;

    public FileStorageBackendRegistryImpl(LocalFileStorageBackend localBackend,
                                          UploadProperties uploadProperties,
                                          @Autowired(required = false) AliyunOssFileStorageBackend aliyunBackend) {
        this.localBackend = localBackend;
        this.uploadProperties = uploadProperties;
        this.aliyunBackend = aliyunBackend;
    }

    @Override
    public FileStorageBackend defaultBackend() {
        return require(uploadProperties.getDefaultStorageType());
    }

    @Override
    public FileStorageBackend require(String storageType) {
        if (StoredFile.STORAGE_ALIYUN.equalsIgnoreCase(storageType)) {
            if (aliyunBackend == null) {
                throw ValidationException.format("阿里云 OSS 未启用，请在 app.upload.aliyun.enabled=true 并配置凭证");
            }
            return aliyunBackend;
        }
        if (StoredFile.STORAGE_LOCAL.equalsIgnoreCase(storageType)) {
            return localBackend;
        }
        throw ValidationException.format("不支持的存储类型: " + storageType);
    }

    @Override
    public boolean isAliyunAvailable() {
        return aliyunBackend != null;
    }
}
