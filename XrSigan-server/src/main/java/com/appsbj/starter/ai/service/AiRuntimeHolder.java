package com.appsbj.starter.ai.service;

import com.appsbj.starter.config.ai.AiModuleProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.appsbj.starter.ai.service.AiOpenAiClientFactory.OpenAiClients;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 可热替换的 ChatClient / Embedding / VectorStore。
 * <p>
 * Spring AI 自动配置的 Bean 在启动时钉死；管理端改 key/模型后走本 Holder。
 */
@Component
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiRuntimeHolder {

    static final String SYSTEM_PROMPT_BASE = """
            你是 XrSigan 管理端助手。
            XrSigan 是 Spring Boot 企业级管理端底座（用户/组织/权限、可选 CMS、可选工作流、JWT SPA 等），
            不是 Vue/React/Vite 项目脚手架，也没有「一键创建前端工程 / 导出 ZIP」这类能力。
            回答须优先依据检索到的项目文档；资料不足时明确说明不确定，不要编造功能列表。
            表名、字段含义和表关系以知识库中的数据字典（SCHEMA.md）为准；若与其他文档冲突，以 SCHEMA.md 和现行 DDL 为准。
            不要用字典推断当前库里的实时数量。
            若提示中提供了此前对话摘要，请结合摘要理解后续问题。
            不要索要或复述 API Key、密码等敏感明文。
            回答简洁、准确，使用中文。
            """;

    static final String SYSTEM_PROMPT_ASSISTANT = SYSTEM_PROMPT_BASE + """
            当前身份是「普通助手」：依据检索到的项目文档回答产品、配置与使用问题。
            本模式不查询实时业务数据。若用户询问用户数量、配置现值、知识库索引状态等即时事实，
            请说明需要切换到「运维只读 Agent」，不要猜测数字或开关状态。
            """;

    static final String SYSTEM_PROMPT_OPS = SYSTEM_PROMPT_BASE + """
            当前身份是「运维只读 Agent」：只读排查，不能改用户、改配置或执行写入。
            涉及实时数量、开关状态、知识库索引状态时，必须先调用可用工具获取事实，不要猜测。
            当用户询问知识库要不要重建、检索不到、索引是否可用时，必须按多步执行：
            1. 调用 getAiKnowledgeStatus，查看索引篇数/块数、是否正在重建、错误与 rebuildSignals；
            2. 调用 getSystemConfig，configKey=ai.provider，读取当前 Embedding/对话模型等脱敏配置；
            3. 综合两步结果给出明确建议：建议重建 / 暂不必重建 / 正在重建请等待，并写清依据。
            只能建议用户在对话页点击「重建知识库索引」，禁止声称已经重建或要求提供 API Key。
            """;

    static final String SYSTEM_PROMPT_OPS_NO_TOOLS = SYSTEM_PROMPT_BASE + """
            当前身份是「运维只读 Agent」，但运行时未启用 Tool（模型可能不支持工具调用）。
            无法查询实时业务数据；请依据文档回答，并明确说明即时数量/配置现值当前不可用。
            """;

    static final String SYSTEM_PROMPT_WITH_TOOLS = SYSTEM_PROMPT_OPS;

    /** @deprecated 使用 {@link #SYSTEM_PROMPT_BASE} / {@link #SYSTEM_PROMPT_WITH_TOOLS} */
    @Deprecated
    static final String SYSTEM_PROMPT = SYSTEM_PROMPT_WITH_TOOLS;

    private static final Logger log = LoggerFactory.getLogger(AiRuntimeHolder.class);

    private final AiOpenAiClientFactory clientFactory;
    private final AiModuleProperties moduleProperties;
    private final ObjectProvider<AiAdminTools> adminTools;

    private final AtomicReference<AiProviderSettings> settingsRef = new AtomicReference<>();
    private final AtomicReference<ChatClient> assistantClientRef = new AtomicReference<>();
    private final AtomicReference<ChatClient> opsClientRef = new AtomicReference<>();
    private final AtomicReference<ChatClient> plainClientRef = new AtomicReference<>();
    private final AtomicReference<EmbeddingModel> embeddingModelRef = new AtomicReference<>();
    private final AtomicReference<VectorStore> vectorStoreRef = new AtomicReference<>();
    private final AtomicReference<RetrievalAugmentationAdvisor> ragAdvisorRef = new AtomicReference<>();

    public AiRuntimeHolder(AiOpenAiClientFactory clientFactory,
                           AiModuleProperties moduleProperties,
                           ObjectProvider<AiAdminTools> adminTools) {
        this.clientFactory = clientFactory;
        this.moduleProperties = moduleProperties;
        this.adminTools = adminTools;
    }

    public ChatClient chatClient() {
        AiProviderSettings settings = settingsRef.get();
        String profile = settings != null ? settings.resolvedDefaultAgentProfile() : AiAgentProfile.ASSISTANT;
        return chatClient(profile);
    }

    public ChatClient chatClient(String agentProfile) {
        if (AiAgentProfile.OPS_READONLY.equals(AiAgentProfile.normalize(agentProfile))) {
            ChatClient ops = opsClientRef.get();
            return ops != null ? ops : assistantClientRef.get();
        }
        return assistantClientRef.get();
    }

    /** 无 RAG、无 Tool 的客户端，用于会话摘要等内部调用。 */
    public ChatClient plainChatClient() {
        return plainClientRef.get();
    }

    public EmbeddingModel embeddingModel() {
        return embeddingModelRef.get();
    }

    public VectorStore vectorStore() {
        return vectorStoreRef.get();
    }

    public AiProviderSettings currentSettings() {
        return settingsRef.get();
    }

    /**
     * 用生效配置重建运行时客户端。
     *
     * @param reloadStoreFile true 时尝试加载已有向量文件（embedding 模型未变时）
     * @return true 表示建议重建索引
     */
    public synchronized boolean apply(AiProviderSettings settings, boolean reloadStoreFile) {
        Objects.requireNonNull(settings, "settings");
        if (!settings.hasApiKey()) {
            assistantClientRef.set(null);
            opsClientRef.set(null);
            plainClientRef.set(null);
            embeddingModelRef.set(null);
            vectorStoreRef.set(null);
            ragAdvisorRef.set(null);
            settingsRef.set(settings);
            log.warn("AI 运行时：API Key 为空，ChatClient 已清空");
            return false;
        }

        AiProviderSettings previous = settingsRef.get();
        boolean embeddingModelChanged = previous != null
                && !Objects.equals(trim(previous.embeddingModel()), trim(settings.embeddingModel()));
        boolean endpointChanged = previous != null && (
                !Objects.equals(trim(previous.baseUrl()), trim(settings.baseUrl()))
                        || !Objects.equals(previous.apiKey(), settings.apiKey())
        );

        OpenAiClients chatClients = clientFactory.createClients(settings);
        Duration embedTimeout = Duration.ofMillis(moduleProperties.getRag().resolvedEmbedTimeoutMs());
        OpenAiClients embedClients = clientFactory.createClients(settings, embedTimeout);
        OpenAiChatModel chatModel = clientFactory.createChatModel(chatClients, settings);
        EmbeddingModel embeddingModel = clientFactory.createEmbeddingModel(embedClients, settings);
        VectorStore vectorStore = clientFactory.createVectorStore(embeddingModel);

        boolean needsReindex = embeddingModelChanged || (previous != null && endpointChanged);
        boolean shouldLoad = reloadStoreFile && !embeddingModelChanged;
        if (shouldLoad && vectorStore instanceof AiLibraryVectorStore libraryStore) {
            libraryStore.bindEmbeddingModel(embeddingModel);
            try {
                AiKnowledgeIndexer.LoadResult loaded = AiKnowledgeIndexer.loadPersistedStores(libraryStore, moduleProperties);
                if (loaded.any()) {
                    log.info("AI 运行时：已加载向量库 shards={} legacy={}", loaded.shardCount(), loaded.legacyLoaded());
                } else {
                    needsReindex = true;
                }
            } catch (Exception e) {
                log.warn("AI 运行时：加载向量库失败，建议重建索引：{}", e.getMessage());
                needsReindex = true;
            }
        } else if (embeddingModelChanged) {
            needsReindex = true;
        }

        RetrievalAugmentationAdvisor advisor = null;
        if (moduleProperties.getRag().isEnabled()) {
            AiModuleProperties.Rag rag = moduleProperties.getRag();
            advisor = clientFactory.createRagAdvisor(
                    vectorStore,
                    chatModel,
                    rag.getTopK(),
                    rag.getSimilarityThreshold(),
                    moduleProperties.getMemory().isRewriteQuery());
        }

        Object tools = settings.toolsEnabled() ? adminTools.getIfAvailable() : null;
        ChatClient assistantClient = clientFactory.createChatClient(
                chatModel, advisor, null, SYSTEM_PROMPT_ASSISTANT);
        String opsPrompt = tools != null ? SYSTEM_PROMPT_OPS : SYSTEM_PROMPT_OPS_NO_TOOLS;
        ChatClient opsClient = clientFactory.createChatClient(chatModel, advisor, tools, opsPrompt);
        ChatClient plainClient = clientFactory.createChatClient(
                chatModel, null, null, "你负责压缩对话摘要。只输出摘要正文，不要解释。");

        settingsRef.set(settings);
        embeddingModelRef.set(embeddingModel);
        vectorStoreRef.set(vectorStore);
        ragAdvisorRef.set(advisor);
        assistantClientRef.set(assistantClient);
        opsClientRef.set(opsClient);
        plainClientRef.set(plainClient);

        log.info("AI 运行时已刷新：chat={}, embedding={}, source={}, toolsEnabled={}, toolsBound={}, defaultProfile={}, embedTimeoutMs={}, needsReindex={}",
                settings.chatModel(), settings.embeddingModel(),
                settings.fromDatabase() ? "database" : "yaml",
                settings.toolsEnabled(), tools != null, settings.resolvedDefaultAgentProfile(),
                embedTimeout.toMillis(), needsReindex);
        return needsReindex;
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
