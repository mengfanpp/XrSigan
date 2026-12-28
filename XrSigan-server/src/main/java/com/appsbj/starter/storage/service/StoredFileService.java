package com.appsbj.starter.storage.service;

import com.appsbj.starter.storage.entity.StoredFile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

public interface StoredFileService {

    Page<StoredFile> searchForAdmin(String keyword, String category, String storageType, String bizModule, Pageable pageable);

    Optional<StoredFile> findActiveById(UUID id);

    StoredFile upload(MultipartFile file, String bizModule, String uploadedBy);

    void delete(UUID id, boolean deletePhysical);

    /** 解析本地物理路径，并校验落在存储根目录内 */
    Path resolveLocalPath(StoredFile file);

    /** 按存储类型输出文件内容（本地读盘 / OSS 代理或 CDN 跳转） */
    void writeContent(UUID id, HttpServletRequest request, HttpServletResponse response) throws IOException;
}
