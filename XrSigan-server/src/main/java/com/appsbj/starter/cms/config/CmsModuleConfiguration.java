package com.appsbj.starter.cms.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 始终加载 CMS 模块配置属性（与是否启用模块无关）。
 */
@Configuration
@EnableConfigurationProperties(CmsModuleProperties.class)
public class CmsModuleConfiguration {
}
