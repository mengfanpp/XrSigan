package com.appsbj.starter.ai.service;

/**
 * 生效中的 AI 供应商配置（YAML 默认或 DB 覆盖）。
 */
public record AiProviderSettings(
        String baseUrl,
        String apiKey,
        String chatModel,
        String embeddingModel,
        boolean toolsEnabled,
        String defaultAgentProfile,
        boolean fromDatabase
) {
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String resolvedDefaultAgentProfile() {
        return AiAgentProfile.normalize(defaultAgentProfile);
    }
}
