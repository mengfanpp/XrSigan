package com.appsbj.sigan.ai.service;

import com.appsbj.sigan.ai.config.AiProviderConfigKeys;
import com.appsbj.sigan.dto.admin.AdminAiSettingsForm;
import com.appsbj.sigan.system.entity.SystemConfig;
import com.appsbj.sigan.system.service.SystemConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * AI 供应商配置：system_configs ↔ 表单 ↔ {@link AiRuntimeHolder}。
 */
@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiProviderSettingsService {

    private static final Logger log = LoggerFactory.getLogger(AiProviderSettingsService.class);
    private static final ObjectMapper MAPPER = JsonMapper.shared();

    private static final String PROP_API_KEY = "spring.ai.openai.api-key";
    private static final String PROP_BASE_URL = "spring.ai.openai.base-url";
    private static final String PROP_CHAT_MODEL = "spring.ai.openai.chat.options.model";
    private static final String PROP_EMBEDDING_MODEL = "spring.ai.openai.embedding.options.model";

    @Autowired
    private SystemConfigService systemConfigService;

    @Autowired
    private Environment environment;

    @Autowired
    private AiRuntimeHolder runtimeHolder;

    @Autowired
    private AiOpenAiClientFactory clientFactory;

    public AdminAiSettingsForm buildForm() {
        AiProviderSettings effective = resolveEffective();
        AdminAiSettingsForm form = new AdminAiSettingsForm();
        form.setBaseUrl(effective.baseUrl());
        form.setChatModel(effective.chatModel());
        form.setEmbeddingModel(effective.embeddingModel());
        form.setToolsEnabled(effective.toolsEnabled());
        form.setDefaultAgentProfile(effective.resolvedDefaultAgentProfile());
        form.setApiKeyConfigured(effective.hasApiKey());
        form.setApiKeyMasked(maskApiKey(effective.apiKey()));
        form.setApiKey("");
        form.setSource(effective.fromDatabase() ? "database" : "yaml");
        return form;
    }

    public AdminAiSettingsForm saveForm(AdminAiSettingsForm form) {
        AiProviderSettings before = resolveEffective();
        String apiKey = resolveApiKeyForSave(form, before);
        String baseUrl = AiProviderUrlValidator.requireSafeBaseUrl(requireText(form.getBaseUrl(), "Base URL"));
        String chatModel = requireText(form.getChatModel(), "对话模型");
        String embeddingModel = requireText(form.getEmbeddingModel(), "Embedding 模型");
        boolean toolsEnabled = form.getToolsEnabled() != null
                ? form.getToolsEnabled()
                : defaultToolsEnabled(chatModel);
        String defaultAgentProfile = AiAgentProfile.normalize(
                form.getDefaultAgentProfile() != null ? form.getDefaultAgentProfile() : before.defaultAgentProfile());

        ObjectNode node = MAPPER.createObjectNode();
        node.put("baseUrl", baseUrl.trim());
        node.put("apiKey", apiKey);
        node.put("chatModel", chatModel.trim());
        node.put("embeddingModel", embeddingModel.trim());
        node.put("toolsEnabled", toolsEnabled);
        node.put("defaultAgentProfile", defaultAgentProfile);

        SystemConfig config = systemConfigService.findEntityByConfigKey(AiProviderConfigKeys.PROVIDER)
                .orElseGet(SystemConfig::new);
        config.setConfigKey(AiProviderConfigKeys.PROVIDER);
        config.setDescription("AI 助手供应商配置（OpenAI 兼容）");
        config.setValueType(SystemConfig.ValueType.JSON);
        config.setConfigValue(node.toString());
        systemConfigService.save(config);
        systemConfigService.evictConfigCache(AiProviderConfigKeys.PROVIDER);

        AiProviderSettings next = new AiProviderSettings(
                baseUrl.trim(), apiKey, chatModel.trim(), embeddingModel.trim(),
                toolsEnabled, defaultAgentProfile, true);
        boolean needsReindex = runtimeHolder.apply(next, !embeddingModelChanged(before, next));

        AdminAiSettingsForm result = buildForm();
        result.setNeedsReindex(needsReindex || embeddingModelChanged(before, next) || endpointChanged(before, next));
        return result;
    }

    /**
     * 用请求体（或当前生效配置）试调 chat + embedding，不落库。
     */
    public Map<String, Object> testConnection(AdminAiSettingsForm form) {
        AiProviderSettings current = resolveEffective();
        String apiKey = form != null && StringUtils.hasText(form.getApiKey())
                ? form.getApiKey().trim()
                : current.apiKey();
        String baseUrl = form != null && StringUtils.hasText(form.getBaseUrl())
                ? form.getBaseUrl().trim()
                : current.baseUrl();
        String chatModel = form != null && StringUtils.hasText(form.getChatModel())
                ? form.getChatModel().trim()
                : current.chatModel();
        String embeddingModel = form != null && StringUtils.hasText(form.getEmbeddingModel())
                ? form.getEmbeddingModel().trim()
                : current.embeddingModel();

        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalArgumentException("请填写 API Key，或先保存有效配置");
        }
        baseUrl = AiProviderUrlValidator.requireSafeBaseUrl(baseUrl);

        AiProviderSettings probe = new AiProviderSettings(
                baseUrl, apiKey, chatModel, embeddingModel,
                current.toolsEnabled(), current.defaultAgentProfile(), false);
        var clients = clientFactory.createClients(probe);
        OpenAiChatModel chat = clientFactory.createChatModel(clients, probe);
        EmbeddingModel embedding = clientFactory.createEmbeddingModel(clients, probe);

        ChatResponse chatResponse = chat.call(new org.springframework.ai.chat.prompt.Prompt("ping"));
        String chatPreview = chatResponse != null && chatResponse.getResult() != null
                && chatResponse.getResult().getOutput() != null
                ? String.valueOf(chatResponse.getResult().getOutput().getText())
                : "";
        if (chatPreview.length() > 80) {
            chatPreview = chatPreview.substring(0, 80) + "…";
        }

        float[] vector = embedding.embed("xrsigan");
        int dims = vector != null ? vector.length : 0;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("ok", true);
        data.put("chatModel", chatModel);
        data.put("embeddingModel", embeddingModel);
        data.put("embeddingDimensions", dims);
        data.put("chatPreview", chatPreview);
        return data;
    }

    public AiProviderSettings resolveEffective() {
        Optional<SystemConfig> configOpt = systemConfigService.findByConfigKey(AiProviderConfigKeys.PROVIDER);
        if (configOpt.isPresent() && StringUtils.hasText(configOpt.get().getConfigValue())) {
            try {
                JsonNode node = MAPPER.readTree(configOpt.get().getConfigValue());
                String apiKey = text(node, "apiKey");
                if (!StringUtils.hasText(apiKey)) {
                    apiKey = env(PROP_API_KEY, "");
                }
                String chatModel = firstNonBlank(text(node, "chatModel"), env(PROP_CHAT_MODEL, "qwen-plus"));
                boolean toolsEnabled = bool(node, "toolsEnabled", defaultToolsEnabled(chatModel));
                String defaultAgentProfile = AiAgentProfile.normalize(text(node, "defaultAgentProfile"));
                return new AiProviderSettings(
                        firstNonBlank(text(node, "baseUrl"), env(PROP_BASE_URL, "")),
                        apiKey,
                        chatModel,
                        firstNonBlank(text(node, "embeddingModel"), env(PROP_EMBEDDING_MODEL, "text-embedding-v3")),
                        toolsEnabled,
                        defaultAgentProfile,
                        true
                );
            } catch (Exception e) {
                log.warn("解析 ai.provider 失败，回退 YAML：{}", e.getMessage());
            }
        }
        return yamlDefaults();
    }

    public AiProviderSettings yamlDefaults() {
        String chatModel = env(PROP_CHAT_MODEL, "qwen-plus");
        return new AiProviderSettings(
                env(PROP_BASE_URL, "https://dashscope.aliyuncs.com/compatible-mode/v1"),
                env(PROP_API_KEY, ""),
                chatModel,
                env(PROP_EMBEDDING_MODEL, "text-embedding-v3"),
                defaultToolsEnabled(chatModel),
                AiAgentProfile.ASSISTANT,
                false
        );
    }

    private String resolveApiKeyForSave(AdminAiSettingsForm form, AiProviderSettings before) {
        if (form != null && StringUtils.hasText(form.getApiKey())) {
            return form.getApiKey().trim();
        }
        if (before != null && before.hasApiKey()) {
            return before.apiKey();
        }
        throw new IllegalArgumentException("请填写 API Key");
    }

    private static boolean embeddingModelChanged(AiProviderSettings before, AiProviderSettings next) {
        if (before == null) {
            return false;
        }
        return !ObjectsEquals(before.embeddingModel(), next.embeddingModel());
    }

    private static boolean endpointChanged(AiProviderSettings before, AiProviderSettings next) {
        if (before == null) {
            return false;
        }
        return !ObjectsEquals(before.baseUrl(), next.baseUrl())
                || !ObjectsEquals(before.apiKey(), next.apiKey());
    }

    private static boolean ObjectsEquals(String a, String b) {
        String x = a == null ? "" : a.trim();
        String y = b == null ? "" : b.trim();
        return x.equals(y);
    }

    private String env(String key, String defaultValue) {
        String value = environment.getProperty(key);
        return StringUtils.hasText(value) ? value.trim() : defaultValue;
    }

    private static String text(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return null;
        }
        String value = child.asString();
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static boolean bool(JsonNode node, String field, boolean defaultValue) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return defaultValue;
        }
        if (child.isBoolean()) {
            return child.asBoolean();
        }
        String raw = child.asString();
        if (!StringUtils.hasText(raw)) {
            return defaultValue;
        }
        return Boolean.parseBoolean(raw.trim());
    }

    /**
     * 部分本地模型（如 gemma3）经 Ollama OpenAI 兼容口不支持 tools；未显式配置时按模型名推断。
     */
    static boolean defaultToolsEnabled(String chatModel) {
        if (!StringUtils.hasText(chatModel)) {
            return true;
        }
        String m = chatModel.trim().toLowerCase(java.util.Locale.ROOT);
        return !m.contains("gemma");
    }

    private static String firstNonBlank(String primary, String fallback) {
        return StringUtils.hasText(primary) ? primary : fallback;
    }

    private static String requireText(String value, String label) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(label + " 不能为空");
        }
        return value;
    }

    static String maskApiKey(String apiKey) {
        if (!StringUtils.hasText(apiKey)) {
            return "";
        }
        String key = apiKey.trim();
        if (key.length() <= 8) {
            return "****";
        }
        return key.substring(0, 3) + "****" + key.substring(key.length() - 4);
    }
}
