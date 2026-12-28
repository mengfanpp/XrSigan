package com.appsbj.starter.ai.service;

import com.appsbj.starter.ai.config.AiProviderConfigKeys;
import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.config.ai.AiModuleProperties;
import com.appsbj.starter.system.entity.SystemConfig;
import com.appsbj.starter.system.service.SystemConfigService;
import com.appsbj.starter.user.repository.UserRepository;
import com.appsbj.starter.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 管理端 AI 只读工具：实时用户数 / 配置摘要 / 知识库状态。
 * <p>
 * 禁止写入；敏感配置 key 脱敏或不返回。
 */
@Component
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiAdminTools {

    private static final Logger log = LoggerFactory.getLogger(AiAdminTools.class);

    private static final Set<String> BLOCKED_CONFIG_KEYS = Set.of(
            AiProviderConfigKeys.PROVIDER.toLowerCase(Locale.ROOT)
    );

    private final UserService userService;
    private final UserRepository userRepository;
    private final SystemConfigService systemConfigService;
    private final AiModuleProperties moduleProperties;
    private final ObjectProvider<AiKnowledgeIndexer> knowledgeIndexer;
    private final ObjectProvider<AiProviderSettingsService> providerSettingsService;

    public AiAdminTools(UserService userService,
                        UserRepository userRepository,
                        SystemConfigService systemConfigService,
                        AiModuleProperties moduleProperties,
                        ObjectProvider<AiKnowledgeIndexer> knowledgeIndexer,
                        ObjectProvider<AiProviderSettingsService> providerSettingsService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.systemConfigService = systemConfigService;
        this.moduleProperties = moduleProperties;
        this.knowledgeIndexer = knowledgeIndexer;
        this.providerSettingsService = providerSettingsService;
    }

    @Tool(description = "查询系统用户数量（总数、启用、禁用、已删除）。回答用户数/账号规模时必须调用本工具，不要猜测。")
    public Map<String, Object> countUsers() {
        long enabled = userService.countByStatus(BaseObj.ENABLED);
        long disabled = userService.countByStatus(BaseObj.DISABLED);
        long deleted = userService.countByStatus(BaseObj.DELETED);
        long total = userRepository.count();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("enabled", enabled);
        data.put("disabled", disabled);
        data.put("deleted", deleted);
        log.debug("AI tool countUsers total={}", total);
        return data;
    }

    @Tool(description = "按 configKey 只读查询配置摘要。普通 key 读 system_configs；ai.provider 只返回对话/Embedding 模型等脱敏摘要，不含 API Key。判断要不要重建索引前应读取 ai.provider。")
    public Map<String, Object> getSystemConfig(
            @ToolParam(description = "配置键，例如 system.name、ai.provider") String configKey) {
        Map<String, Object> data = new LinkedHashMap<>();
        if (!StringUtils.hasText(configKey)) {
            data.put("found", false);
            data.put("error", "configKey 不能为空");
            return data;
        }
        String key = configKey.trim();
        data.put("configKey", key);
        if (AiProviderConfigKeys.PROVIDER.equalsIgnoreCase(key)) {
            return sanitizedProviderConfig(data);
        }
        if (isSensitiveConfigKey(key)) {
            data.put("found", true);
            data.put("sensitive", true);
            data.put("message", "该配置含敏感信息，不能通过助手直接展示明文");
            Optional<SystemConfig> opt = systemConfigService.findByConfigKey(key);
            opt.ifPresent(c -> {
                data.put("description", c.getDescription());
                data.put("valueType", c.getValueType() != null ? c.getValueType().name() : null);
            });
            return data;
        }
        Optional<SystemConfig> opt = systemConfigService.findByConfigKey(key);
        if (opt.isEmpty()) {
            data.put("found", false);
            data.put("message", "未找到该配置键");
            return data;
        }
        SystemConfig config = opt.get();
        data.put("found", true);
        data.put("description", config.getDescription());
        data.put("valueType", config.getValueType() != null ? config.getValueType().name() : null);
        data.put("status", config.getStatus());
        data.put("value", maskIfNeeded(key, config.getConfigValue(), config.getValueType()));
        return data;
    }

    @Tool(description = "查询 AI 助手与知识库运行状态：是否启用 RAG、上次索引篇数/块数、上传文件数、错误信息，以及是否像需要重建的信号。判断要不要重建时先调用本工具，再读取 ai.provider。")
    public Map<String, Object> getAiKnowledgeStatus() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("aiEnabled", moduleProperties.isEnabled());
        data.put("ragEnabled", moduleProperties.getRag().isEnabled());
        data.put("ragTopK", moduleProperties.getRag().getTopK());
        data.put("ragSimilarityThreshold", moduleProperties.getRag().getSimilarityThreshold());
        AiKnowledgeIndexer indexer = knowledgeIndexer.getIfAvailable();
        if (indexer == null) {
            data.put("indexerAvailable", false);
            data.put("message", "RAG 索引器未装配");
            data.put("rebuildSignals", rebuildSignals(false, false, 0, 0, 0, 0, null));
            return data;
        }
        AiKnowledgeIndexer.KnowledgeStatus status = indexer.status();
        data.put("indexerAvailable", true);
        data.put("indexing", status.indexing());
        data.put("indexingLibraryId", status.indexingLibraryId());
        data.put("storeFileExists", status.storeFileExists());
        data.put("storePath", status.storePath());
        data.put("lastIndexedAt", status.lastIndexedAt() != null ? status.lastIndexedAt().toString() : null);
        data.put("lastDocumentCount", status.lastDocumentCount());
        data.put("lastChunkCount", status.lastChunkCount());
        data.put("lastError", status.lastError());
        data.put("extraDirs", status.extraDirs());
        data.put("uploadedFileCount", status.uploadedFileCount());
        data.put("libraryCount", status.libraryCount());
        data.put("autoReindexMode", status.autoReindexMode());
        data.put("indexingChunkDone", status.indexingChunkDone());
        data.put("indexingChunkTotal", status.indexingChunkTotal());
        data.put("rebuildSignals", rebuildSignals(
                status.indexing(),
                status.storeFileExists(),
                status.lastDocumentCount(),
                status.lastChunkCount(),
                status.uploadedFileCount(),
                status.libraryCount(),
                status.lastError()));
        data.put("nextStepHint", "继续调用 getSystemConfig，configKey=ai.provider，核对当前 Embedding 模型后再给出是否重建的建议。不要直接执行重建。");
        return data;
    }

    private Map<String, Object> sanitizedProviderConfig(Map<String, Object> data) {
        data.put("found", true);
        data.put("sensitive", true);
        data.put("message", "已返回脱敏后的 AI 供应商摘要，不含 API Key");
        AiProviderSettingsService settingsService = providerSettingsService.getIfAvailable();
        if (settingsService == null) {
            data.put("available", false);
            data.put("message", "AI 供应商配置服务未装配");
            return data;
        }
        AiProviderSettings settings = settingsService.resolveEffective();
        data.put("available", true);
        data.put("source", settings.fromDatabase() ? "database" : "yaml");
        data.put("baseUrl", settings.baseUrl());
        data.put("chatModel", settings.chatModel());
        data.put("embeddingModel", settings.embeddingModel());
        data.put("toolsEnabled", settings.toolsEnabled());
        data.put("defaultAgentProfile", settings.resolvedDefaultAgentProfile());
        data.put("apiKeyConfigured", settings.hasApiKey());
        data.put("ragEnabled", moduleProperties.getRag().isEnabled());
        return data;
    }

    private static Map<String, Object> rebuildSignals(boolean indexing,
                                                      boolean storeFileExists,
                                                      int lastDocumentCount,
                                                      int lastChunkCount,
                                                      int uploadedFileCount,
                                                      int libraryCount,
                                                      String lastError) {
        Map<String, Object> signals = new LinkedHashMap<>();
        boolean emptyIndex = lastChunkCount <= 0 || lastDocumentCount <= 0;
        boolean hasSources = uploadedFileCount > 0 || libraryCount > 0;
        boolean hasError = StringUtils.hasText(lastError);
        signals.put("indexing", indexing);
        signals.put("storeMissing", !storeFileExists);
        signals.put("emptyIndex", emptyIndex);
        signals.put("hasSources", hasSources);
        signals.put("hasError", hasError);
        signals.put("likelyNeedsReindex", !indexing && (hasError || !storeFileExists || (emptyIndex && hasSources)));
        return signals;
    }

    static boolean isSensitiveConfigKey(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        if (BLOCKED_CONFIG_KEYS.contains(lower)) {
            return true;
        }
        return lower.contains("password")
                || lower.contains("secret")
                || lower.contains("api-key")
                || lower.contains("apikey")
                || lower.contains("api_key")
                || lower.contains("token")
                || lower.contains("credential");
    }

    static String maskIfNeeded(String key, String value, SystemConfig.ValueType valueType) {
        if (value == null) {
            return null;
        }
        if (valueType == SystemConfig.ValueType.JSON && looksLikeSecretJson(value)) {
            return "[JSON 已脱敏，可能含密钥字段]";
        }
        if (isSensitiveConfigKey(key)) {
            return AiProviderSettingsService.maskApiKey(value);
        }
        if (value.length() > 2000) {
            return value.substring(0, 2000) + "…(截断)";
        }
        return value;
    }

    private static boolean looksLikeSecretJson(String json) {
        String lower = json.toLowerCase(Locale.ROOT);
        return lower.contains("\"apikey\"")
                || lower.contains("\"api_key\"")
                || lower.contains("\"password\"")
                || lower.contains("\"secret\"");
    }
}
