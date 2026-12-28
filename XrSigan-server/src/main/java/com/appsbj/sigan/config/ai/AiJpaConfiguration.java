package com.appsbj.sigan.config.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@EntityScan(basePackages = "com.appsbj.sigan.ai.entity")
@EnableJpaRepositories(basePackages = "com.appsbj.sigan.ai.repository")
public class AiJpaConfiguration {
}
