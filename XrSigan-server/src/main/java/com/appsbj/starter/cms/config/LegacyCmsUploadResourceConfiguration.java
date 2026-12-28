package com.appsbj.starter.cms.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 早期 CMS 曾把上传目录匿名映射到 {@code /uploads/**}。
 * 公开文件统一走 {@code /files/{id}}，不再暴露磁盘目录。
 */
@ConditionalOnCmsEnabled
@Configuration
public class LegacyCmsUploadResourceConfiguration implements WebMvcConfigurer {
}
