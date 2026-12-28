package com.appsbj.starter.storage.backend.aliyun;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.storage.backend.FileCategoryResolver;
import com.appsbj.starter.storage.backend.FileStorageBackend;
import com.appsbj.starter.storage.backend.StorageResult;
import com.appsbj.starter.storage.config.UploadProperties;
import com.appsbj.starter.storage.entity.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Component
@ConditionalOnProperty(prefix = "app.upload.aliyun", name = "enabled", havingValue = "true")
public class AliyunOssFileStorageBackend implements FileStorageBackend {

    private static final Logger logger = LoggerFactory.getLogger(AliyunOssFileStorageBackend.class);

    private final OSS ossClient;
    private final UploadProperties uploadProperties;

    public AliyunOssFileStorageBackend(OSS ossClient, UploadProperties uploadProperties) {
        this.ossClient = ossClient;
        this.uploadProperties = uploadProperties;
    }

    @Override
    public String storageType() {
        return StoredFile.STORAGE_ALIYUN;
    }

    @Override
    public StorageResult store(MultipartFile file, String bizModule) {
        UploadProperties.Aliyun aliyun = AliyunOssSupport.requireConfig(uploadProperties);
        String originalName = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String objectKey = AliyunOssSupport.buildObjectKey(aliyun, bizModule, originalName);
        String bucket = aliyun.getBucket().trim();

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        if (file.getContentType() != null && !file.getContentType().isBlank()) {
            metadata.setContentType(file.getContentType());
        }

        try (InputStream inputStream = file.getInputStream()) {
            ossClient.putObject(bucket, objectKey, inputStream, metadata);
        } catch (IOException e) {
            throw ValidationException.format("OSS 文件上传失败");
        } catch (Exception e) {
            logger.warn("OSS 上传失败: bucket={}, key={}, error={}", bucket, objectKey, e.getMessage());
            throw ValidationException.format("OSS 文件上传失败");
        }

        String category = FileCategoryResolver.resolve(file.getContentType(), originalName);
        return new StorageResult(
                storageType(),
                objectKey,
                "",
                file.getContentType(),
                file.getSize(),
                category
        );
    }

    @Override
    public void delete(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return;
        }
        UploadProperties.Aliyun aliyun = uploadProperties.getAliyun();
        if (aliyun.getBucket() == null || aliyun.getBucket().isBlank()) {
            return;
        }
        try {
            AliyunOssSupport.validateObjectKey(aliyun, storedPath);
            ossClient.deleteObject(aliyun.getBucket().trim(), storedPath);
        } catch (ValidationException ignored) {
            // 非法 key 不阻断逻辑删除
        } catch (Exception e) {
            logger.warn("OSS 删除失败: key={}, error={}", storedPath, e.getMessage());
        }
    }
}
