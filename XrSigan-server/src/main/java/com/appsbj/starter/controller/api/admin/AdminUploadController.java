package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.dto.admin.AdminStoredFileDto;
import com.appsbj.starter.storage.backend.FileStorageBackendRegistry;
import com.appsbj.starter.storage.config.UploadProperties;
import com.appsbj.starter.storage.entity.StoredFile;
import com.appsbj.starter.storage.service.StoredFileService;
import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.util.core.FileUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/uploads")
public class AdminUploadController {

    @Autowired private StoredFileService storedFileService;
    @Autowired private UploadProperties uploadProperties;
    @Autowired private FileStorageBackendRegistry storageBackendRegistry;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminStoredFileDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String storageType,
            @RequestParam(required = false) String bizModule) {
        AdminApiSupport.require(permissionService, "uploads", "list");
        Pageable pageable = PageRequest.of(page, size);
        Page<StoredFile> files = storedFileService.searchForAdmin(
                blankToNull(keyword), blankToNull(category), blankToNull(storageType), blankToNull(bizModule), pageable);
        return ResponseEntity.ok(ApiResponse.success("获取成功", files.map(this::toDto)));
    }

    @GetMapping("/meta")
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "uploads", "list");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("categories", List.of(
                Map.of("value", "image", "label", "图片"),
                Map.of("value", "pdf", "label", "PDF"),
                Map.of("value", "video", "label", "视频"),
                Map.of("value", "other", "label", "其他")
        ));
        meta.put("storageTypes", List.of(
                Map.of("value", "local", "label", "本地"),
                Map.of("value", "aliyun", "label", "阿里云")
        ));
        meta.put("maxUploadSize", uploadProperties.getMaxSize());
        meta.put("maxUploadSizeLabel", FileUtil.formatFileSize(uploadProperties.getMaxSize()));
        meta.put("defaultStorage", uploadProperties.getStorage());
        meta.put("aliyunEnabled", storageBackendRegistry.isAliyunAvailable());
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<AdminStoredFileDto>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "bizModule", defaultValue = "general") String bizModule) {
        AdminApiSupport.require(permissionService, "uploads", "create");
        try {
            StoredFile stored = storedFileService.upload(file, bizModule, AdminApiSupport.currentUsername());
            return ResponseEntity.ok(ApiResponse.success("上传成功", toDto(stored)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean physical) {
        AdminApiSupport.require(permissionService, "uploads", "delete");
        try {
            storedFileService.delete(id, physical);
            return ResponseEntity.ok(ApiResponse.success("文件已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private AdminStoredFileDto toDto(StoredFile file) {
        AdminStoredFileDto dto = new AdminStoredFileDto();
        dto.setId(file.getId());
        dto.setOriginalName(file.getOriginalName());
        dto.setPublicUrl(file.getPublicUrl());
        dto.setContentType(file.getContentType());
        dto.setFileSize(file.getFileSize());
        dto.setFormattedFileSize(file.getFormattedFileSize());
        dto.setCategory(file.getCategory());
        dto.setCategoryLabel(file.resolveCategoryLabel());
        dto.setStorageType(file.getStorageType());
        dto.setBizModule(file.getBizModule());
        dto.setUploadedBy(file.getUploadedBy());
        dto.setPreviewableImage(file.isPreviewableImage());
        dto.setPreviewablePdf(file.isPreviewablePdf());
        dto.setPreviewableVideo(file.isPreviewableVideo());
        dto.setCreatedAt(file.getCreatedAt());
        return dto;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
