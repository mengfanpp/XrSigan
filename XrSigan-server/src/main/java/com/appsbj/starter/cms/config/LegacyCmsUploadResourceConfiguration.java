package com.appsbj.starter.cms.config;

import com.appsbj.starter.storage.config.UploadProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

/**
 * 兼容 br_cms 早期 {@code /uploads/cms/...} 静态路径（新上传走 {@code /files/{id}}）。
 */
@ConditionalOnCmsEnabled
@Configuration
public class LegacyCmsUploadResourceConfiguration implements WebMvcConfigurer {

    @Autowired
    private UploadProperties uploadProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = uploadProperties.resolveRoot().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
