package com.appsbj.starter.storage.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;

@Configuration
public class UploadResourceConfiguration implements WebMvcConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(UploadResourceConfiguration.class);

    @Autowired
    private UploadProperties uploadProperties;

    @PostConstruct
    public void ensureUploadDirectory() throws IOException {
        if (uploadProperties.isLocalStorage()) {
            Files.createDirectories(uploadProperties.resolveRoot());
            logger.info("本地上传目录: {}，存储模式: local", uploadProperties.resolveRoot());
        } else {
            logger.info("存储模式: aliyun，bucket={}", uploadProperties.getAliyun().getBucket());
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!uploadProperties.isLocalStorage() || !uploadProperties.isDirectAccess()) {
            return;
        }
        logger.warn("app.upload.direct-access=true：磁盘目录将通过 {} 直接暴露，生产环境不推荐",
                uploadProperties.normalizePublicUrlPrefix());
        String prefix = uploadProperties.normalizePublicUrlPrefix();
        if (prefix == null || prefix.isBlank()) {
            prefix = "/uploads";
        }
        String pattern = prefix.endsWith("/") ? prefix + "**" : prefix + "/**";
        String location = uploadProperties.resolveRoot().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler(pattern).addResourceLocations(location);
    }
}
