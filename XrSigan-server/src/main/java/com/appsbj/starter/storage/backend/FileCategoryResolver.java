package com.appsbj.starter.storage.backend;

import com.appsbj.starter.util.core.FileUtil;

import java.util.Locale;
import java.util.Set;

public final class FileCategoryResolver {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");
    private static final Set<String> SAFE_IMAGE_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp", "image/bmp"
    );
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "webm", "ogg", "mov", "avi", "mkv");

    private FileCategoryResolver() {
    }

    /** CMS / 图片上传允许的扩展名（不含 SVG，避免内联脚本 XSS） */
    public static boolean isSafeRasterImage(String contentType, String originalFilename) {
        if (contentType != null) {
            String ct = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
            if (SAFE_IMAGE_CONTENT_TYPES.contains(ct)) {
                return true;
            }
            if (ct.contains("svg")) {
                return false;
            }
        }
        String ext = FileUtil.getFileExtension(originalFilename).toLowerCase(Locale.ROOT);
        return IMAGE_EXTENSIONS.contains(ext) && !"svg".equals(ext);
    }

    public static boolean isSvg(String contentType, String originalFilename) {
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).contains("svg")) {
            return true;
        }
        return "svg".equalsIgnoreCase(FileUtil.getFileExtension(originalFilename));
    }

    public static String resolve(String contentType, String originalFilename) {
        if (isSvg(contentType, originalFilename)) {
            // SVG 不作为可预览图片，避免 inline 执行脚本
            return StoredFileCategories.OTHER;
        }
        if (contentType != null) {
            String ct = contentType.toLowerCase(Locale.ROOT);
            if (ct.startsWith("image/")) {
                return StoredFileCategories.IMAGE;
            }
            if (ct.startsWith("video/")) {
                return StoredFileCategories.VIDEO;
            }
            if ("application/pdf".equals(ct)) {
                return StoredFileCategories.PDF;
            }
        }
        String ext = FileUtil.getFileExtension(originalFilename).toLowerCase(Locale.ROOT);
        if (IMAGE_EXTENSIONS.contains(ext)) {
            return StoredFileCategories.IMAGE;
        }
        if (VIDEO_EXTENSIONS.contains(ext)) {
            return StoredFileCategories.VIDEO;
        }
        if ("pdf".equals(ext)) {
            return StoredFileCategories.PDF;
        }
        return StoredFileCategories.OTHER;
    }

    /** 避免 backend 层依赖 entity */
    public static final class StoredFileCategories {
        public static final String IMAGE = "image";
        public static final String PDF = "pdf";
        public static final String VIDEO = "video";
        public static final String OTHER = "other";

        private StoredFileCategories() {
        }
    }
}
