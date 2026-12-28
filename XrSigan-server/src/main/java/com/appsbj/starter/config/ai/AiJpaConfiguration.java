package com.appsbj.starter.config.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@EntityScan(basePackages = "com.appsbj.starter.ai.entity")
@EnableJpaRepositories(basePackages = "com.appsbj.starter.ai.repository")
public class AiJpaConfiguration {
}
