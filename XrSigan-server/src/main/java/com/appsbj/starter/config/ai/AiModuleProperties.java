package com.appsbj.starter.config.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring AI 模块开关（默认关闭）。
 * <p>
 * 启用：{@code app.ai.enabled=true}，且 {@code spring.ai.model.chat=openai} 并配置 API Key。
 * RAG：见 docs/development/SPRING_AI_RAG_SPIKE.md。
 */
@ConfigurationProperties(prefix = "app.ai")
public class AiModuleProperties {

    private boolean enabled = false;

    private Rag rag = new Rag();

    private Tools tools = new Tools();

    private Memory memory = new Memory();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Rag getRag() {
        return rag;
    }

    public void setRag(Rag rag) {
        this.rag = rag;
    }

    public Tools getTools() {
        return tools;
    }

    public void setTools(Tools tools) {
        this.tools = tools;
    }

    public Memory getMemory() {
        return memory;
    }

    public void setMemory(Memory memory) {
        this.memory = memory;
    }

    public static class Tools {

        /** 单次用户提问内最多执行多少次 Tool。 */
        private int maxRounds = 8;

        /** 单次 Tool 执行超时（毫秒）。 */
        private long timeoutMs = 15_000L;

        public int getMaxRounds() {
            return maxRounds;
        }

        public void setMaxRounds(int maxRounds) {
            this.maxRounds = maxRounds;
        }

        public long getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(long timeoutMs) {
            this.timeoutMs = timeoutMs;
        }
    }

    public static class Rag {

        /** 是否挂载检索增强；需同时启用 embedding。 */
        private boolean enabled = true;

        /** SimpleVectorStore 持久化路径。 */
        private String storePath = System.getProperty("user.home") + "/.xrsigan/ai-vector-store.json";

        private int topK = 5;

        private double similarityThreshold = 0.45;

        /** @deprecated 启动不再自动重建；仅手动「重建索引」。保留字段以免旧配置报错。 */
        @Deprecated
        private boolean forceReindex = false;

        /** 工作目录下额外 Markdown 目录（递归索引 *.md，存在才索引），默认整个 docs。 */
        private List<String> extraDirs = new ArrayList<>(List.of("docs/db"));

        /** 管理端上传的知识文件目录。 */
        private String uploadDir = System.getProperty("user.home") + "/.xrsigan/ai-knowledge-uploads";

        /** 单文件上传上限（字节），默认 10MB。 */
        private long maxUploadBytes = 10 * 1024 * 1024L;

        /**
         * 内容变更后的重建策略：{@code async} 小库后台重建；{@code prompt} 仅提示手动；{@code off} 不提示也不自动。
         */
        private String autoReindex = "async";

        /** 变更字节不超过此值且库内文件数不大时才允许 async（默认 2MB）。 */
        private long autoReindexMaxBytes = 2 * 1024 * 1024L;

        /** 库内上传/抓取文件数不超过此值才允许 async。 */
        private int autoReindexMaxLibraryFiles = 30;

        /** 重建/Embedding HTTP 超时（毫秒）。对话仍用默认 60s。 */
        private long embedTimeoutMs = 180_000L;

        /** 重建时每批写入向量库的切块数。 */
        private int embedBatchSize = 24;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getStorePath() {
            return storePath;
        }

        public void setStorePath(String storePath) {
            this.storePath = storePath;
        }

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }

        public double getSimilarityThreshold() {
            return similarityThreshold;
        }

        public void setSimilarityThreshold(double similarityThreshold) {
            this.similarityThreshold = similarityThreshold;
        }

        public boolean isForceReindex() {
            return forceReindex;
        }

        public void setForceReindex(boolean forceReindex) {
            this.forceReindex = forceReindex;
        }

        public List<String> getExtraDirs() {
            return extraDirs;
        }

        public void setExtraDirs(List<String> extraDirs) {
            this.extraDirs = extraDirs;
        }

        public String getUploadDir() {
            return uploadDir;
        }

        public void setUploadDir(String uploadDir) {
            this.uploadDir = uploadDir;
        }

        public long getMaxUploadBytes() {
            return maxUploadBytes;
        }

        public void setMaxUploadBytes(long maxUploadBytes) {
            this.maxUploadBytes = maxUploadBytes;
        }

        public String getAutoReindex() {
            return autoReindex;
        }

        public void setAutoReindex(String autoReindex) {
            this.autoReindex = autoReindex;
        }

        public long getAutoReindexMaxBytes() {
            return autoReindexMaxBytes;
        }

        public void setAutoReindexMaxBytes(long autoReindexMaxBytes) {
            this.autoReindexMaxBytes = autoReindexMaxBytes;
        }

        public int getAutoReindexMaxLibraryFiles() {
            return autoReindexMaxLibraryFiles;
        }

        public void setAutoReindexMaxLibraryFiles(int autoReindexMaxLibraryFiles) {
            this.autoReindexMaxLibraryFiles = autoReindexMaxLibraryFiles;
        }

        public long getEmbedTimeoutMs() {
            return embedTimeoutMs;
        }

        public void setEmbedTimeoutMs(long embedTimeoutMs) {
            this.embedTimeoutMs = embedTimeoutMs;
        }

        public int getEmbedBatchSize() {
            return embedBatchSize;
        }

        public void setEmbedBatchSize(int embedBatchSize) {
            this.embedBatchSize = embedBatchSize;
        }

        public long resolvedEmbedTimeoutMs() {
            return embedTimeoutMs > 0 ? embedTimeoutMs : 180_000L;
        }

        public int resolvedEmbedBatchSize() {
            int size = embedBatchSize > 0 ? embedBatchSize : 24;
            return Math.min(size, 128);
        }
    }

    /**
     * 多轮对话上下文：按 token 滑窗、摘要较早轮次、必要时改写检索问句。
     */
    public static class Memory {

        /** 注入提示词的历史 token 预算（不含系统提示与 RAG 片段）。 */
        private int maxPromptTokens = 6000;

        /** 历史消息条数上限，与 token 预算同时生效。 */
        private int maxPromptMessages = 20;

        /** 对话超出窗口时，把更早轮次压成会话摘要。 */
        private boolean summarizeEnabled = true;

        /** 会话摘要的 token 上限。 */
        private int summaryMaxTokens = 400;

        /** 较早轮次超过该 token 数才调用模型生成摘要；更短则直接摘录。 */
        private int summarizeMinTokens = 240;

        /** 跟进提问时，用近期对话改写 RAG 检索问句。 */
        private boolean rewriteQuery = true;

        public int getMaxPromptTokens() {
            return maxPromptTokens;
        }

        public void setMaxPromptTokens(int maxPromptTokens) {
            this.maxPromptTokens = maxPromptTokens;
        }

        public int getMaxPromptMessages() {
            return maxPromptMessages;
        }

        public void setMaxPromptMessages(int maxPromptMessages) {
            this.maxPromptMessages = maxPromptMessages;
        }

        public boolean isSummarizeEnabled() {
            return summarizeEnabled;
        }

        public void setSummarizeEnabled(boolean summarizeEnabled) {
            this.summarizeEnabled = summarizeEnabled;
        }

        public int getSummaryMaxTokens() {
            return summaryMaxTokens;
        }

        public void setSummaryMaxTokens(int summaryMaxTokens) {
            this.summaryMaxTokens = summaryMaxTokens;
        }

        public int getSummarizeMinTokens() {
            return summarizeMinTokens;
        }

        public void setSummarizeMinTokens(int summarizeMinTokens) {
            this.summarizeMinTokens = summarizeMinTokens;
        }

        public boolean isRewriteQuery() {
            return rewriteQuery;
        }

        public void setRewriteQuery(boolean rewriteQuery) {
            this.rewriteQuery = rewriteQuery;
        }

        public int resolvedMaxPromptTokens() {
            return maxPromptTokens > 0 ? maxPromptTokens : 6000;
        }

        public int resolvedMaxPromptMessages() {
            int size = maxPromptMessages > 0 ? maxPromptMessages : 20;
            return Math.min(size, 64);
        }

        public int resolvedSummaryMaxTokens() {
            return summaryMaxTokens > 0 ? summaryMaxTokens : 400;
        }

        public int resolvedSummarizeMinTokens() {
            return summarizeMinTokens > 0 ? summarizeMinTokens : 240;
        }
    }
}
