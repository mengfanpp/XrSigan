package com.appsbj.starter.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 启动时用 YAML/DB 生效配置初始化 {@link AiRuntimeHolder}（早于知识库索引）。
 */
@Component
@Order(40)
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiRuntimeBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AiRuntimeBootstrap.class);

    private final AiProviderSettingsService settingsService;
    private final AiRuntimeHolder runtimeHolder;

    public AiRuntimeBootstrap(AiProviderSettingsService settingsService, AiRuntimeHolder runtimeHolder) {
        this.settingsService = settingsService;
        this.runtimeHolder = runtimeHolder;
    }

    @Override
    public void run(ApplicationArguments args) {
        AiProviderSettings settings = settingsService.resolveEffective();
        if (!settings.hasApiKey()) {
            log.warn("AI 运行时：未配置 API Key（YAML/DB），对话与 RAG 暂不可用");
            runtimeHolder.apply(settings, false);
            return;
        }
        runtimeHolder.apply(settings, true);
        log.info("AI 运行时已初始化（source={}）", settings.fromDatabase() ? "database" : "yaml");
    }
}
