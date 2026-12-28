package com.appsbj.starter.storage.backend.local;

import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.storage.backend.FileCategoryResolver;
import com.appsbj.starter.storage.backend.FileStorageBackend;
import com.appsbj.starter.storage.backend.StorageObjectPathBuilder;
import com.appsbj.starter.storage.backend.StorageResult;
import com.appsbj.starter.storage.config.UploadProperties;
import com.appsbj.starter.storage.entity.StoredFile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class LocalFileStorageBackend implements FileStorageBackend {

    private final UploadProperties uploadProperties;

    public LocalFileStorageBackend(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @Override
    public String storageType() {
        return StoredFile.STORAGE_LOCAL;
    }

    @Override
    public StorageResult store(MultipartFile file, String bizModule) {
        String originalName = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String relativePath = StorageObjectPathBuilder.buildObjectKey(bizModule, originalName);

        Path targetFile = uploadProperties.resolveRoot().resolve(relativePath);
        try {
            Files.createDirectories(targetFile.getParent());
            file.transferTo(targetFile.toFile());
        } catch (IOException e) {
            throw ValidationException.format("文件保存失败");
        }

        String category = FileCategoryResolver.resolve(file.getContentType(), originalName);
        return new StorageResult(
                storageType(),
                relativePath,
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
        try {
            Path root = uploadProperties.resolveRoot().toRealPath();
            Path path = root.resolve(storedPath.replace('\\', '/')).normalize();
            if (!path.startsWith(root)) {
                return;
            }
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // 物理文件删除失败不阻断逻辑删除
        }
    }
}
