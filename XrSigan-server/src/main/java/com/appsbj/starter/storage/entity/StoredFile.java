package com.appsbj.starter.storage.entity;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.util.core.FileUtil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "stored_files")
public class StoredFile extends BaseObj {

    public static final String STORAGE_LOCAL = "local";
    public static final String STORAGE_ALIYUN = "aliyun";

    public static final String CATEGORY_IMAGE = "image";
    public static final String CATEGORY_PDF = "pdf";
    public static final String CATEGORY_VIDEO = "video";
    public static final String CATEGORY_OTHER = "other";

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    @Column(name = "stored_path", nullable = false, length = 500)
    private String storedPath;

    @Column(name = "public_url", nullable = false, length = 1000)
    private String publicUrl;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(nullable = false, length = 20)
    private String category = CATEGORY_OTHER;

    @Column(name = "storage_type", nullable = false, length = 20)
    private String storageType = STORAGE_LOCAL;

    @Column(name = "biz_module", length = 50)
    private String bizModule;

    @Column(name = "uploaded_by", length = 100)
    private String uploadedBy;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getStoredPath() { return storedPath; }
    public void setStoredPath(String storedPath) { this.storedPath = storedPath; }
    public String getPublicUrl() { return publicUrl; }
    public void setPublicUrl(String publicUrl) { this.publicUrl = publicUrl; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStorageType() { return storageType; }
    public void setStorageType(String storageType) { this.storageType = storageType; }
    public String getBizModule() { return bizModule; }
    public void setBizModule(String bizModule) { this.bizModule = bizModule; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }

    public String resolveCategoryLabel() {
        return switch (category == null ? "" : category) {
            case CATEGORY_IMAGE -> "图片";
            case CATEGORY_PDF -> "PDF";
            case CATEGORY_VIDEO -> "视频";
            default -> "其他";
        };
    }

    public boolean isPreviewableImage() {
        return CATEGORY_IMAGE.equals(category);
    }

    public boolean isPreviewableVideo() {
        return CATEGORY_VIDEO.equals(category);
    }

    public boolean isPreviewablePdf() {
        return CATEGORY_PDF.equals(category);
    }

    public String getFormattedFileSize() {
        return FileUtil.formatFileSize(fileSize == null ? 0L : fileSize);
    }
}
