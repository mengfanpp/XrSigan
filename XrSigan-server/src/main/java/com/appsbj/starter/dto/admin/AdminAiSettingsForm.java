package com.appsbj.starter.dto.admin;

/**
 * AI 助手运行时配置表单（管理端）。
 * <p>
 * 读：{@code apiKey} 为空，{@code apiKeyMasked} 脱敏展示；写：{@code apiKey} 空表示保留原值。
 */
public class AdminAiSettingsForm {

    private String baseUrl;
    private String apiKey;
    private String apiKeyMasked;
    private boolean apiKeyConfigured;
    private String chatModel;
    private String embeddingModel;
    /** 是否向模型注册 Tool（部分本地模型如 gemma3 不支持） */
    private Boolean toolsEnabled;
    /** 新对话默认 Profile：assistant | ops-readonly */
    private String defaultAgentProfile;
    /** yaml | database */
    private String source;
    private Boolean needsReindex;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiKeyMasked() {
        return apiKeyMasked;
    }

    public void setApiKeyMasked(String apiKeyMasked) {
        this.apiKeyMasked = apiKeyMasked;
    }

    public boolean isApiKeyConfigured() {
        return apiKeyConfigured;
    }

    public void setApiKeyConfigured(boolean apiKeyConfigured) {
        this.apiKeyConfigured = apiKeyConfigured;
    }

    public String getChatModel() {
        return chatModel;
    }

    public void setChatModel(String chatModel) {
        this.chatModel = chatModel;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public Boolean getToolsEnabled() {
        return toolsEnabled;
    }

    public void setToolsEnabled(Boolean toolsEnabled) {
        this.toolsEnabled = toolsEnabled;
    }

    public String getDefaultAgentProfile() {
        return defaultAgentProfile;
    }

    public void setDefaultAgentProfile(String defaultAgentProfile) {
        this.defaultAgentProfile = defaultAgentProfile;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Boolean getNeedsReindex() {
        return needsReindex;
    }

    public void setNeedsReindex(Boolean needsReindex) {
        this.needsReindex = needsReindex;
    }
}
