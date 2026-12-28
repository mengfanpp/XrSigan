package com.appsbj.starter.storage.backend.aliyun;

import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.storage.backend.StorageObjectPathBuilder;
import com.appsbj.starter.storage.config.UploadProperties;

public final class AliyunOssSupport {

    private AliyunOssSupport() {
    }

    public static UploadProperties.Aliyun requireConfig(UploadProperties uploadProperties) {
        UploadProperties.Aliyun aliyun = uploadProperties.getAliyun();
        if (aliyun.getEndpoint() == null || aliyun.getEndpoint().isBlank()) {
            throw ValidationException.format("请配置 app.upload.aliyun.endpoint");
        }
        if (aliyun.getBucket() == null || aliyun.getBucket().isBlank()) {
            throw ValidationException.format("请配置 app.upload.aliyun.bucket");
        }
        if (aliyun.getAccessKeyId() == null || aliyun.getAccessKeyId().isBlank()
                || aliyun.getAccessKeySecret() == null || aliyun.getAccessKeySecret().isBlank()) {
            throw ValidationException.format("请配置 app.upload.aliyun.access-key-id 与 access-key-secret");
        }
        return aliyun;
    }

    public static String normalizeEndpoint(String endpoint) {
        String value = endpoint.trim();
        if (value.startsWith("https://")) {
            value = value.substring("https://".length());
        } else if (value.startsWith("http://")) {
            value = value.substring("http://".length());
        }
        return value.replaceAll("/+$", "");
    }

    static String buildObjectKey(UploadProperties.Aliyun aliyun, String bizModule, String originalFilename) {
        String key = StorageObjectPathBuilder.buildObjectKey(bizModule, originalFilename);
        String prefix = aliyun.getPrefix();
        if (prefix == null || prefix.isBlank()) {
            return key;
        }
        String normalizedPrefix = StorageObjectPathBuilder.normalizeKey(prefix);
        if (normalizedPrefix.endsWith("/")) {
            normalizedPrefix = normalizedPrefix.substring(0, normalizedPrefix.length() - 1);
        }
        return normalizedPrefix + "/" + key;
    }

    static void validateObjectKey(UploadProperties.Aliyun aliyun, String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            throw ValidationException.format("OSS 对象键无效");
        }
        String normalized = StorageObjectPathBuilder.normalizeKey(objectKey);
        if (normalized.contains("..")) {
            throw ValidationException.format("非法 OSS 对象键");
        }
        String prefix = aliyun.getPrefix();
        if (prefix == null || prefix.isBlank()) {
            if (!normalized.startsWith("files/")) {
                throw ValidationException.format("非法 OSS 对象键");
            }
            return;
        }
        String normalizedPrefix = StorageObjectPathBuilder.normalizeKey(prefix);
        if (normalizedPrefix.endsWith("/")) {
            normalizedPrefix = normalizedPrefix.substring(0, normalizedPrefix.length() - 1);
        }
        if (!normalized.startsWith(normalizedPrefix + "/")) {
            throw ValidationException.format("非法 OSS 对象键");
        }
    }

    static String resolveCdnUrl(UploadProperties.Aliyun aliyun, String objectKey) {
        if (!aliyun.isAccessViaCdn()) {
            return null;
        }
        String base = aliyun.getPublicBaseUrl();
        if (base == null || base.isBlank()) {
            return null;
        }
        base = base.trim().replaceAll("/+$", "");
        String key = StorageObjectPathBuilder.normalizeKey(objectKey);
        return base + "/" + key;
    }
}
