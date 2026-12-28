package com.appsbj.starter.ai.service;

import com.appsbj.starter.ai.entity.AiChatMessage;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 把落库消息编成提示词：附带 Tool/引用摘要，再按 token 与条数截取近期窗口。
 */
public final class AiChatPromptAssembler {

    public record Window(List<AiChatMessage> older, List<Message> recent, int recentTokens) {
    }

    private AiChatPromptAssembler() {
    }

    public static Window window(List<AiChatMessage> stored, int maxTokens, int maxMessages) {
        List<AiChatMessage> usable = usableMessages(stored);
        if (usable.isEmpty()) {
            return new Window(List.of(), List.of(), 0);
        }
        int tokenBudget = Math.max(256, maxTokens);
        int messageBudget = Math.max(2, maxMessages);
        List<AiChatMessage> recentStored = new ArrayList<>();
        int tokens = 0;
        for (int i = usable.size() - 1; i >= 0; i--) {
            AiChatMessage item = usable.get(i);
            int cost = AiTokenEstimator.count(formatForPrompt(item));
            boolean overTokens = !recentStored.isEmpty() && tokens + cost > tokenBudget;
            boolean overCount = recentStored.size() >= messageBudget;
            if (overTokens || overCount) {
                break;
            }
            recentStored.add(0, item);
            tokens += cost;
        }
        if (!recentStored.isEmpty()
                && AiChatMessage.ROLE_ASSISTANT.equals(recentStored.get(0).getRole())) {
            int firstIndex = usable.indexOf(recentStored.get(0));
            if (firstIndex > 0) {
                AiChatMessage previous = usable.get(firstIndex - 1);
                if (AiChatMessage.ROLE_USER.equals(previous.getRole())) {
                    recentStored.add(0, previous);
                    tokens += AiTokenEstimator.count(formatForPrompt(previous));
                } else {
                    recentStored.remove(0);
                }
            } else {
                recentStored.remove(0);
            }
        }
        int split = usable.size() - recentStored.size();
        List<AiChatMessage> older = split > 0 ? List.copyOf(usable.subList(0, split)) : List.of();
        List<Message> recent = toPromptMessages(recentStored, tokenBudget);
        return new Window(older, recent, tokens);
    }

    public static List<Message> toPromptMessages(List<AiChatMessage> stored, int maxTokens) {
        List<Message> messages = new ArrayList<>();
        int remaining = Math.max(64, maxTokens);
        for (AiChatMessage item : stored) {
            String text = formatForPrompt(item);
            if (!StringUtils.hasText(text)) {
                continue;
            }
            if (AiTokenEstimator.count(text) > remaining && remaining > 32) {
                text = AiTokenEstimator.truncateToTokens(text, remaining);
            }
            remaining -= AiTokenEstimator.count(text);
            if (AiChatMessage.ROLE_ASSISTANT.equals(item.getRole())) {
                messages.add(new AssistantMessage(text));
            } else {
                messages.add(new UserMessage(text));
            }
            if (remaining <= 0) {
                break;
            }
        }
        return messages;
    }

    public static String formatForPrompt(AiChatMessage message) {
        if (message == null) {
            return "";
        }
        String content = message.getContent() != null ? message.getContent().trim() : "";
        if (!AiChatMessage.ROLE_ASSISTANT.equals(message.getRole())) {
            return content;
        }
        StringBuilder text = new StringBuilder(content);
        String tools = toolBrief(message.getToolsJson());
        if (StringUtils.hasText(tools)) {
            if (!text.isEmpty()) {
                text.append("\n\n");
            }
            text.append("[本轮工具]\n").append(tools);
        }
        String sources = sourceBrief(message.getSourcesJson());
        if (StringUtils.hasText(sources)) {
            if (!text.isEmpty()) {
                text.append("\n\n");
            }
            text.append("[本轮引用]\n").append(sources);
        }
        return text.toString().trim();
    }

    public static String transcript(List<AiChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (AiChatMessage item : messages) {
            String line = formatForPrompt(item);
            if (!StringUtils.hasText(line)) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append('\n');
            }
            String role = AiChatMessage.ROLE_ASSISTANT.equals(item.getRole()) ? "助手" : "用户";
            text.append(role).append("：").append(line);
        }
        return text.toString();
    }

    public static String extractiveSummary(List<AiChatMessage> older, String existingSummary, int maxTokens) {
        StringBuilder text = new StringBuilder();
        if (StringUtils.hasText(existingSummary)) {
            text.append(existingSummary.trim());
        }
        String transcript = transcript(older);
        if (StringUtils.hasText(transcript)) {
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(transcript);
        }
        return AiTokenEstimator.truncateToTokens(text.toString().trim(), Math.max(64, maxTokens));
    }

    static String toolBrief(String toolsJson) {
        List<Map<String, Object>> rows = AiToolEventSupport.parseJsonToMaps(toolsJson);
        if (rows.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (Map<String, Object> row : rows) {
            String status = stringVal(row.get("status"));
            if (StringUtils.hasText(status) && "start".equalsIgnoreCase(status)) {
                continue;
            }
            String label = firstNonBlank(stringVal(row.get("label")), stringVal(row.get("name")), "工具");
            String summary = firstNonBlank(stringVal(row.get("summary")), stringVal(row.get("error")));
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append("- ").append(label);
            if (StringUtils.hasText(summary)) {
                text.append("：").append(summary);
            }
        }
        return text.toString();
    }

    static String sourceBrief(String sourcesJson) {
        List<Map<String, Object>> rows = AiRagCitationSupport.parseJsonToMaps(sourcesJson);
        if (rows.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (Map<String, Object> row : rows) {
            String title = firstNonBlank(stringVal(row.get("title")), stringVal(row.get("source")));
            if (!StringUtils.hasText(title)) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append("、");
            }
            text.append(title);
        }
        return text.toString();
    }

    private static List<AiChatMessage> usableMessages(List<AiChatMessage> stored) {
        if (stored == null || stored.isEmpty()) {
            return List.of();
        }
        List<AiChatMessage> usable = new ArrayList<>();
        for (AiChatMessage item : stored) {
            if (item == null) {
                continue;
            }
            if (StringUtils.hasText(formatForPrompt(item))) {
                usable.add(item);
            }
        }
        return usable;
    }

    private static String stringVal(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }
}
