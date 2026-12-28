package com.appsbj.starter.ai.service;

import com.openai.client.OpenAIClient;
import com.openai.client.OpenAIClientAsync;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.openai.setup.OpenAiSetup;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 按运行时配置组装 OpenAI 兼容客户端与 Spring AI 模型。
 */
@Component
public class AiOpenAiClientFactory {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(60);
    private static final int DEFAULT_MAX_RETRIES = 2;

    public record OpenAiClients(OpenAIClient sync, OpenAIClientAsync async) {
    }

    public OpenAiClients createClients(AiProviderSettings settings) {
        return createClients(settings, DEFAULT_TIMEOUT);
    }

    public OpenAiClients createClients(AiProviderSettings settings, Duration timeout) {
        if (settings == null || !settings.hasApiKey()) {
            throw new IllegalArgumentException("API Key 未配置");
        }
        Duration effective = timeout != null && !timeout.isZero() && !timeout.isNegative()
                ? timeout
                : DEFAULT_TIMEOUT;
        String baseUrl = blankToNull(settings.baseUrl());
        String apiKey = settings.apiKey().trim();
        String model = settings.chatModel();
        OpenAIClient sync = OpenAiSetup.setupSyncClient(
                baseUrl,
                apiKey,
                null,
                null,
                null,
                null,
                false,
                false,
                model,
                effective,
                DEFAULT_MAX_RETRIES,
                null,
                Map.of(),
                ObservationRegistry.NOOP,
                null,
                List.of()
        );
        // ChatModel.Builder 若未显式设置 async，会用 options（无 key）再造一个客户端，触发
        // "At least one credential source must be specified"
        OpenAIClientAsync async = OpenAiSetup.setupAsyncClient(
                baseUrl,
                apiKey,
                null,
                null,
                null,
                null,
                false,
                false,
                model,
                effective,
                DEFAULT_MAX_RETRIES,
                null,
                Map.of(),
                ObservationRegistry.NOOP,
                null,
                List.of()
        );
        return new OpenAiClients(sync, async);
    }

    public OpenAIClient createClient(AiProviderSettings settings) {
        return createClients(settings).sync();
    }

    public OpenAiChatModel createChatModel(OpenAiClients clients, AiProviderSettings settings) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(settings.chatModel())
                .baseUrl(blankToNull(settings.baseUrl()))
                .apiKey(settings.apiKey().trim())
                .build();
        return OpenAiChatModel.builder()
                .openAiClient(clients.sync())
                .openAiClientAsync(clients.async())
                .options(options)
                .observationRegistry(ObservationRegistry.NOOP)
                .build();
    }

    public EmbeddingModel createEmbeddingModel(OpenAiClients clients, AiProviderSettings settings) {
        OpenAiEmbeddingOptions options = OpenAiEmbeddingOptions.builder()
                .model(settings.embeddingModel())
                .build();
        return OpenAiEmbeddingModel.builder()
                .openAiClient(clients.sync())
                .options(options)
                .observationRegistry(ObservationRegistry.NOOP)
                .build();
    }

    public VectorStore createVectorStore(EmbeddingModel embeddingModel) {
        AiLibraryVectorStore store = new AiLibraryVectorStore();
        store.bindEmbeddingModel(embeddingModel);
        return store;
    }

    public RetrievalAugmentationAdvisor createRagAdvisor(VectorStore vectorStore, int topK, double similarityThreshold) {
        return createRagAdvisor(vectorStore, null, topK, similarityThreshold, false);
    }

    public RetrievalAugmentationAdvisor createRagAdvisor(VectorStore vectorStore,
                                                       OpenAiChatModel chatModel,
                                                       int topK,
                                                       double similarityThreshold,
                                                       boolean rewriteQuery) {
        VectorStoreDocumentRetriever retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .topK(topK)
                .similarityThreshold(similarityThreshold)
                .build();
        ContextualQueryAugmenter augmenter = ContextualQueryAugmenter.builder()
                .allowEmptyContext(false)
                .build();
        RetrievalAugmentationAdvisor.Builder builder = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(retriever)
                .queryAugmenter(augmenter);
        if (rewriteQuery && chatModel != null) {
            // 改写客户端不挂 RAG / Tool，避免检索链路递归
            builder.queryTransformers(new AiConversationQueryTransformer(ChatClient.builder(chatModel)));
        }
        return builder.build();
    }

    public ChatClient createChatClient(OpenAiChatModel chatModel,
                                       RetrievalAugmentationAdvisor ragAdvisor,
                                       Object tools,
                                       String systemPrompt) {
        ChatClient.Builder builder = ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt != null && !systemPrompt.isBlank()
                        ? systemPrompt
                        : AiRuntimeHolder.SYSTEM_PROMPT_BASE);
        if (ragAdvisor != null) {
            builder.defaultAdvisors(ragAdvisor);
        }
        if (tools != null) {
            builder.defaultToolCallbacks(AiObservingToolCallback.wrap(ToolCallbacks.from(tools)));
        }
        return builder.build();
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
