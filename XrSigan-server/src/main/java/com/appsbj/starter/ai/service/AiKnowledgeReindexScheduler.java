package com.appsbj.starter.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * 异步触发按库重建，避免自调用导致 {@code @Async} 失效。
 */
@Component
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@ConditionalOnProperty(name = "app.ai.rag.enabled", havingValue = "true", matchIfMissing = true)
public class AiKnowledgeReindexScheduler {

    private static final Logger log = LoggerFactory.getLogger(AiKnowledgeReindexScheduler.class);

    private final AiKnowledgeIndexer indexer;

    public AiKnowledgeReindexScheduler(AiKnowledgeIndexer indexer) {
        this.indexer = indexer;
    }

    @Async
    public void reindexLibraryAsync(UUID libraryId) {
        try {
            log.info("AI RAG：后台重建知识库 {}", libraryId);
            indexer.reindex(libraryId);
            log.info("AI RAG：后台重建完成 libraryId={}", libraryId);
        } catch (Exception e) {
            log.error("AI RAG：后台重建失败 libraryId={}", libraryId, e);
        }
    }

    @Async
    public void reindexAllAsync() {
        try {
            log.info("AI RAG：后台全量重建开始");
            indexer.reindex();
            log.info("AI RAG：后台全量重建完成");
        } catch (Exception e) {
            log.error("AI RAG：后台全量重建失败", e);
        }
    }
}
