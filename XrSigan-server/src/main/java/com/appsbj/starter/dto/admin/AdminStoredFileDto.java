package com.appsbj.starter.dto.admin;

import java.time.LocalDateTime;
import java.util.UUID;

public class AdminStoredFileDto {

    private UUID id;
    private String originalName;
    private String publicUrl;
    private String contentType;
    private Long fileSize;
    private String formattedFileSize;
    private String category;
    private String categoryLabel;
    private String storageType;
    private String bizModule;
    private String uploadedBy;
    private boolean previewableImage;
    private boolean previewablePdf;
    private boolean previewableVideo;
    private LocalDateTime createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getPublicUrl() { return publicUrl; }
    public void setPublicUrl(String publicUrl) { this.publicUrl = publicUrl; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getFormattedFileSize() { return formattedFileSize; }
    public void setFormattedFileSize(String formattedFileSize) { this.formattedFileSize = formattedFileSize; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCategoryLabel() { return categoryLabel; }
    public void setCategoryLabel(String categoryLabel) { this.categoryLabel = categoryLabel; }
    public String getStorageType() { return storageType; }
    public void setStorageType(String storageType) { this.storageType = storageType; }
    public String getBizModule() { return bizModule; }
    public void setBizModule(String bizModule) { this.bizModule = bizModule; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public boolean isPreviewableImage() { return previewableImage; }
    public void setPreviewableImage(boolean previewableImage) { this.previewableImage = previewableImage; }
    public boolean isPreviewablePdf() { return previewablePdf; }
    public void setPreviewablePdf(boolean previewablePdf) { this.previewablePdf = previewablePdf; }
    public boolean isPreviewableVideo() { return previewableVideo; }
    public void setPreviewableVideo(boolean previewableVideo) { this.previewableVideo = previewableVideo; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
