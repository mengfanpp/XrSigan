package com.appsbj.starter.config.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * RAG 模块开关标记。
 * <p>
 * {@code VectorStore} / {@code RetrievalAugmentationAdvisor} 由 {@code AiRuntimeHolder} 持有，
 * 以便与 Embedding 客户端一并热刷新。见 docs/development/SPRING_AI_SETTINGS.md。
 */
@Configuration
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@ConditionalOnProperty(name = "app.ai.rag.enabled", havingValue = "true", matchIfMissing = true)
public class AiRagConfiguration {
}
