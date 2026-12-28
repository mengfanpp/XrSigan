package com.appsbj.starter.ai.service;

import com.appsbj.starter.ai.entity.AiChatConversation;
import com.appsbj.starter.ai.entity.AiChatMessage;
import com.appsbj.starter.ai.repository.AiChatConversationRepository;
import com.appsbj.starter.config.ai.AiModuleProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 组装多轮提示词：token 滑窗、较早轮次摘要、Tool/引用摘要回灌。
 */
@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiChatContextService {

    private static final Logger log = LoggerFactory.getLogger(AiChatContextService.class);

    private final AiChatHistoryService historyService;
    private final AiChatConversationRepository conversationRepository;
    private final AiRuntimeHolder runtimeHolder;
    private final AiModuleProperties moduleProperties;

    public AiChatContextService(AiChatHistoryService historyService,
                                AiChatConversationRepository conversationRepository,
                                AiRuntimeHolder runtimeHolder,
                                AiModuleProperties moduleProperties) {
        this.historyService = historyService;
        this.conversationRepository = conversationRepository;
        this.runtimeHolder = runtimeHolder;
        this.moduleProperties = moduleProperties;
    }

    @Transactional
    public List<Message> preparePrompt(AiChatConversation conversation) {
        AiModuleProperties.Memory memory = moduleProperties.getMemory();
        List<AiChatMessage> stored = historyService.listMessages(conversation.getId());
        int summaryBudget = memory.isSummarizeEnabled() ? memory.resolvedSummaryMaxTokens() : 0;
        int recentBudget = Math.max(512, memory.resolvedMaxPromptTokens() - summaryBudget);
        AiChatPromptAssembler.Window window = AiChatPromptAssembler.window(
                stored, recentBudget, memory.resolvedMaxPromptMessages());
        List<Message> messages = new ArrayList<>();
        if (memory.isSummarizeEnabled() && !window.older().isEmpty()) {
            String summary = ensureSummary(conversation, stored, window.older(), memory);
            if (StringUtils.hasText(summary)) {
                messages.add(new UserMessage("[此前对话摘要]\n" + summary));
            }
        }
        messages.addAll(window.recent());
        return messages;
    }

    private String ensureSummary(AiChatConversation conversation,
                                 List<AiChatMessage> stored,
                                 List<AiChatMessage> older,
                                 AiModuleProperties.Memory memory) {
        int covered = conversation.resolvedSummaryCoveredCount();
        String existing = conversation.getContextSummary();
        if (covered >= older.size() && StringUtils.hasText(existing) && covered <= stored.size()) {
            return AiTokenEstimator.truncateToTokens(existing.trim(), memory.resolvedSummaryMaxTokens());
        }
        List<AiChatMessage> newlyDropped = covered > 0 && covered < older.size()
                ? older.subList(covered, older.size())
                : older;
        String transcript = AiChatPromptAssembler.transcript(newlyDropped);
        String summary;
        int olderTokens = AiTokenEstimator.count(transcript)
                + (StringUtils.hasText(existing) ? AiTokenEstimator.count(existing) : 0);
        if (olderTokens < memory.resolvedSummarizeMinTokens()) {
            summary = AiChatPromptAssembler.extractiveSummary(
                    newlyDropped, existing, memory.resolvedSummaryMaxTokens());
        } else {
            summary = generateSummary(existing, transcript, memory.resolvedSummaryMaxTokens());
            if (!StringUtils.hasText(summary)) {
                summary = AiChatPromptAssembler.extractiveSummary(
                        newlyDropped, existing, memory.resolvedSummaryMaxTokens());
            }
        }
        if (!StringUtils.hasText(summary)) {
            return existing;
        }
        conversation.setContextSummary(summary);
        conversation.setSummaryCoveredCount(older.size());
        conversationRepository.save(conversation);
        return summary;
    }

    private String generateSummary(String existing, String transcript, int maxTokens) {
        ChatClient client = runtimeHolder.plainChatClient();
        if (client == null || !StringUtils.hasText(transcript)) {
            return null;
        }
        try {
            String prompt = """
                    把较早的管理端对话压缩成不超过 %d 字的中文摘要。
                    保留用户目标、已确认事实、未决问题和关键 Tool 结果。不要编造。
                    已有摘要（可空）：
                    %s

                    新增较早对话：
                    %s
                    """.formatted(Math.max(80, maxTokens),
                    StringUtils.hasText(existing) ? existing.trim() : "（无）",
                    transcript);
            String reply = client.prompt().user(prompt).call().content();
            if (!StringUtils.hasText(reply)) {
                return null;
            }
            return AiTokenEstimator.truncateToTokens(reply.trim(), maxTokens);
        } catch (Exception e) {
            log.warn("生成会话摘要失败：{}", e.getMessage());
            return null;
        }
    }
}
