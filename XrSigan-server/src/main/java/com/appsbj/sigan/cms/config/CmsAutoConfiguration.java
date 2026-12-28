package com.appsbj.sigan.cms.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * CMS 模块启用时的 JPA 扫描配置。
 */
@Configuration
@ConditionalOnProperty(prefix = "app.cms", name = "enabled", havingValue = "true")
@EntityScan(basePackages = "com.appsbj.sigan.cms.entity")
@EnableJpaRepositories(basePackages = "com.appsbj.sigan.cms.repository")
public class CmsAutoConfiguration {
}
