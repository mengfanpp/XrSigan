package com.appsbj.starter.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.preretrieval.query.transformation.CompressionQueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.QueryTransformer;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 跟进提问时把「那它呢」改写成可检索的独立问句。首轮或改写失败则回退原句/上一问。
 */
public final class AiConversationQueryTransformer implements QueryTransformer {

    private static final Logger log = LoggerFactory.getLogger(AiConversationQueryTransformer.class);

    static final PromptTemplate COMPRESSION_TEMPLATE = new PromptTemplate("""
            根据对话历史，把用户的后续问题改写成一条独立、可用于知识库检索的查询。
            只输出改写后的查询，不要解释，不要添加引号。
            若后续问题本身已经完整，原样输出该问题。

            对话历史：
            {history}

            后续问题：
            {query}
            """);

    private final QueryTransformer compression;

    public AiConversationQueryTransformer(ChatClient.Builder chatClientBuilder) {
        this.compression = CompressionQueryTransformer.builder()
                .chatClientBuilder(chatClientBuilder)
                .promptTemplate(COMPRESSION_TEMPLATE)
                .build();
    }

    @Override
    public Query transform(Query query) {
        if (query == null || !hasPriorTurns(query.history())) {
            return query;
        }
        try {
            Query rewritten = compression.transform(query);
            if (rewritten != null && StringUtils.hasText(rewritten.text())) {
                return rewritten;
            }
        } catch (Exception e) {
            log.warn("RAG 问句改写失败，改用近期对话回退：{}", e.getMessage());
        }
        String fallback = heuristicRewrite(query.text(), query.history());
        if (!StringUtils.hasText(fallback) || fallback.equals(query.text())) {
            return query;
        }
        return query.mutate().text(fallback).build();
    }

    static boolean hasPriorTurns(List<Message> history) {
        if (history == null || history.isEmpty()) {
            return false;
        }
        int conversational = 0;
        for (Message message : history) {
            if (message instanceof UserMessage || message instanceof AssistantMessage) {
                conversational++;
            }
            if (conversational > 1) {
                return true;
            }
        }
        return false;
    }

    static String heuristicRewrite(String current, List<Message> history) {
        String question = current != null ? current.trim() : "";
        String previousUser = previousUserText(history, question);
        if (!StringUtils.hasText(previousUser)) {
            return question;
        }
        if (!needsContext(question)) {
            return question;
        }
        return previousUser + "；" + question;
    }

    static boolean needsContext(String question) {
        if (!StringUtils.hasText(question)) {
            return false;
        }
        if (question.contains("这") || question.contains("那") || question.contains("它")
                || question.contains("刚才") || question.contains("上面") || question.contains("之前")
                || question.contains("继续") || question.contains("还有") || question.contains("呢")) {
            return true;
        }
        return question.length() <= 12;
    }

    private static String previousUserText(List<Message> history, String current) {
        if (history == null || history.isEmpty()) {
            return null;
        }
        String lastUser = null;
        String previousUser = null;
        for (Message message : history) {
            if (!(message instanceof UserMessage user) || !StringUtils.hasText(user.getText())) {
                continue;
            }
            previousUser = lastUser;
            lastUser = user.getText().trim();
        }
        if (StringUtils.hasText(lastUser) && lastUser.equals(current)) {
            return previousUser;
        }
        return lastUser;
    }
}
