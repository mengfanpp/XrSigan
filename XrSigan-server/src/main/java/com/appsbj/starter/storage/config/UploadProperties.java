package com.appsbj.starter.storage.config;

import com.appsbj.starter.storage.entity.StoredFile;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.UUID;

@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /**
     * 新上传默认存储：local | aliyun。
     * 历史文件按 stored_files.storage_type 路由，可与默认不同（混存）。
     */
    private String storage = "local";

    /** 本地存储根目录（建议使用绝对路径，且位于 Web 根目录之外） */
    private String path = "uploads/";

    /** 对外访问 URL 前缀，实际地址为 {prefix}/{文件UUID} */
    private String publicUrlPrefix = "/files";

    /**
     * 是否通过 ResourceHandler 直接映射磁盘目录（不推荐，存在目录遍历与批量拉取风险）。
     * 默认 false：仅通过 {@code /files/{id}} 受控访问。
     */
    private boolean directAccess = false;

    /** 单文件最大字节数，默认 10MB */
    private long maxSize = 10_485_760L;

    @NestedConfigurationProperty
    private final Aliyun aliyun = new Aliyun();

    public String getStorage() {
        return storage;
    }

    public void setStorage(String storage) {
        this.storage = storage;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getPublicUrlPrefix() {
        return publicUrlPrefix;
    }

    public void setPublicUrlPrefix(String publicUrlPrefix) {
        this.publicUrlPrefix = publicUrlPrefix;
    }

    public boolean isDirectAccess() {
        return directAccess;
    }

    public void setDirectAccess(boolean directAccess) {
        this.directAccess = directAccess;
    }

    public long getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(long maxSize) {
        this.maxSize = maxSize;
    }

    public Aliyun getAliyun() {
        return aliyun;
    }

    @PostConstruct
    void applyLegacyDefaults() {
        if (isAliyunStorage() && !aliyun.isEnabled()) {
            aliyun.setEnabled(true);
        }
    }

    /** 新上传默认 storage_type */
    public String getDefaultStorageType() {
        if (isAliyunStorage()) {
            return StoredFile.STORAGE_ALIYUN;
        }
        return StoredFile.STORAGE_LOCAL;
    }

    public boolean isLocalStorage() {
        return storage == null || storage.isBlank() || "local".equalsIgnoreCase(storage.trim());
    }

    public boolean isAliyunStorage() {
        return "aliyun".equalsIgnoreCase(storage == null ? "" : storage.trim());
    }

    public java.nio.file.Path resolveRoot() {
        java.nio.file.Path path = java.nio.file.Paths.get(this.path);
        if (!path.isAbsolute()) {
            path = java.nio.file.Paths.get(System.getProperty("user.dir")).resolve(path);
        }
        return path.normalize();
    }

    public String buildPublicUrl(UUID id) {
        return normalizePublicUrlPrefix() + "/" + id;
    }

    public String normalizePublicUrlPrefix() {
        String prefix = publicUrlPrefix;
        if (prefix == null || prefix.isBlank()) {
            return "/files";
        }
        return prefix.startsWith("/") ? prefix.replaceAll("/+$", "") : "/" + prefix.replaceAll("/+$", "");
    }

    public static class Aliyun {
        /** 是否启用 OSS 客户端（混存场景下 local 为默认时也需 true 才能读取历史 OSS 文件） */
        private boolean enabled = false;
        private String endpoint;
        private String bucket;
        private String accessKeyId;
        private String accessKeySecret;
        /** 自定义 CDN / 绑定的 OSS 域名，留空则通过应用代理读取 OSS */
        private String publicBaseUrl;
        /** OSS 对象键前缀，如 web-starter/prod */
        private String prefix;
        /** 配置 public-base-url 后是否 302 跳转 CDN（默认 true） */
        private boolean accessViaCdn = true;

        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getBucket() { return bucket; }
        public void setBucket(String bucket) { this.bucket = bucket; }
        public String getAccessKeyId() { return accessKeyId; }
        public void setAccessKeyId(String accessKeyId) { this.accessKeyId = accessKeyId; }
        public String getAccessKeySecret() { return accessKeySecret; }
        public void setAccessKeySecret(String accessKeySecret) { this.accessKeySecret = accessKeySecret; }
        public String getPublicBaseUrl() { return publicBaseUrl; }
        public void setPublicBaseUrl(String publicBaseUrl) { this.publicBaseUrl = publicBaseUrl; }
        public String getPrefix() { return prefix; }
        public void setPrefix(String prefix) { this.prefix = prefix; }
        public boolean isAccessViaCdn() { return accessViaCdn; }
        public void setAccessViaCdn(boolean accessViaCdn) { this.accessViaCdn = accessViaCdn; }
    }
}
