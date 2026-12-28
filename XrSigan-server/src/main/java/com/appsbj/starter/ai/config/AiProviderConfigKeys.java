package com.appsbj.starter.ai.config;

/**
 * AI 供应商配置在 system_configs 中的 key。
 */
public final class AiProviderConfigKeys {

    private AiProviderConfigKeys() {
    }

    /** JSON：baseUrl / apiKey / chatModel / embeddingModel */
    public static final String PROVIDER = "ai.provider";

    /** JSON：{"extraDirs":["docs"]}，覆盖 YAML app.ai.rag.extra-dirs */
    public static final String RAG_SOURCES = "ai.rag.sources";
}
