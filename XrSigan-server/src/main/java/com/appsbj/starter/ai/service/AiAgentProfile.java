package com.appsbj.starter.ai.service;

import org.springframework.util.StringUtils;

/**
 * 对话 Agent Profile：普通助手走文档 RAG；运维只读 Agent 可调用只读 Tool。
 */
public final class AiAgentProfile {

    public static final String ASSISTANT = "assistant";
    public static final String OPS_READONLY = "ops-readonly";

    public static final String LABEL_ASSISTANT = "普通助手";
    public static final String LABEL_OPS_READONLY = "运维只读 Agent";

    private AiAgentProfile() {
    }

    public static String normalize(String raw) {
        if (!StringUtils.hasText(raw)) {
            return ASSISTANT;
        }
        String value = raw.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
        if (OPS_READONLY.equals(value) || "ops".equals(value)) {
            return OPS_READONLY;
        }
        return ASSISTANT;
    }

    public static boolean isKnown(String raw) {
        if (!StringUtils.hasText(raw)) {
            return false;
        }
        String value = raw.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
        return ASSISTANT.equals(value) || OPS_READONLY.equals(value) || "ops".equals(value);
    }

    /**
     * 请求指定优先；否则沿用会话已存 Profile；再否则用配置默认值。
     */
    public static String resolve(String requested, String conversationStored, String settingsDefault) {
        if (isKnown(requested)) {
            return normalize(requested);
        }
        if (isKnown(conversationStored)) {
            return normalize(conversationStored);
        }
        return normalize(settingsDefault);
    }

    public static boolean usesTools(String profile, boolean toolsEnabled) {
        return toolsEnabled && OPS_READONLY.equals(normalize(profile));
    }

    public static String label(String profile) {
        return OPS_READONLY.equals(normalize(profile)) ? LABEL_OPS_READONLY : LABEL_ASSISTANT;
    }
}
