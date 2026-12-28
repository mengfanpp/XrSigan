package com.appsbj.starter.ai.service;

import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tool 事件展示文案：中文标签、参数摘要、结果摘要。配置值不回传到页面。
 */
public final class AiToolEventSupport {

    private static final ObjectMapper MAPPER = JsonMapper.shared();
    private static final int MAX_TEXT = 180;

    private static final Map<String, String> LABELS = Map.of(
            "countUsers", "查询用户数量",
            "getSystemConfig", "查询系统配置",
            "getAiKnowledgeStatus", "查询知识库状态"
    );

    private AiToolEventSupport() {
    }

    public static String label(String toolName) {
        if (!StringUtils.hasText(toolName)) {
            return "调用工具";
        }
        return LABELS.getOrDefault(toolName, toolName);
    }

    public static String displayArguments(String toolName, String rawArguments) {
        if (!StringUtils.hasText(rawArguments) || "{}".equals(rawArguments.trim())) {
            return null;
        }
        if ("getSystemConfig".equals(toolName)) {
            String key = textField(rawArguments, "configKey");
            return StringUtils.hasText(key) ? key : truncate(rawArguments);
        }
        return truncate(rawArguments);
    }

    public static String summarizeResult(String toolName, String rawArguments, String rawResult) {
        if (!StringUtils.hasText(rawResult)) {
            return "已完成";
        }
        try {
            JsonNode node = MAPPER.readTree(rawResult);
            if ("countUsers".equals(toolName) && node.has("total")) {
                return "总数 " + node.get("total").asString();
            }
            if ("getAiKnowledgeStatus".equals(toolName)) {
                if (node.path("indexing").asBoolean(false)) {
                    return "正在重建索引";
                }
                if (node.path("rebuildSignals").path("likelyNeedsReindex").asBoolean(false)) {
                    return "文档 " + node.path("lastDocumentCount").asInt(0)
                            + " / 块 " + node.path("lastChunkCount").asInt(0)
                            + "，可能需要重建";
                }
                if (node.has("lastDocumentCount") || node.has("lastChunkCount")) {
                    return "文档 " + node.path("lastDocumentCount").asInt(0)
                            + " / 块 " + node.path("lastChunkCount").asInt(0);
                }
            }
            if ("getSystemConfig".equals(toolName)) {
                String key = textField(rawArguments, "configKey");
                if ("ai.provider".equalsIgnoreCase(key) && node.has("embeddingModel")) {
                    return "Embedding " + node.path("embeddingModel").asString();
                }
                if (node.path("sensitive").asBoolean(false)) {
                    return StringUtils.hasText(key) ? key + " 为敏感项" : "敏感配置已隐藏";
                }
                if (!node.path("found").asBoolean(true)) {
                    return StringUtils.hasText(key) ? "未找到 " + key : "未找到该配置";
                }
                return StringUtils.hasText(key) ? "已读取 " + key : "已读取配置";
            }
        } catch (Exception ignored) {
            // 非 JSON 结果走截断展示
        }
        return truncate(rawResult);
    }

    public static String toJson(List<AiToolEvent> events) {
        if (events == null || events.isEmpty()) {
            return null;
        }
        try {
            List<Map<String, Object>> rows = new java.util.ArrayList<>();
            for (AiToolEvent event : events) {
                rows.add(event.toMap());
            }
            return MAPPER.writeValueAsString(rows);
        } catch (Exception e) {
            return null;
        }
    }

    public static List<Map<String, Object>> parseJsonToMaps(String json) {
        if (!StringUtils.hasText(json)) {
            return java.util.List.of();
        }
        try {
            JsonNode root = MAPPER.readTree(json);
            if (!root.isArray()) {
                return java.util.List.of();
            }
            List<Map<String, Object>> rows = new java.util.ArrayList<>();
            for (JsonNode node : root) {
                Map<String, Object> row = new LinkedHashMap<>();
                putText(row, node, "id");
                putText(row, node, "name");
                putText(row, node, "label");
                putText(row, node, "status");
                putText(row, node, "arguments");
                putText(row, node, "summary");
                putText(row, node, "error");
                if (!row.isEmpty()) {
                    rows.add(row);
                }
            }
            return rows;
        } catch (Exception e) {
            return java.util.List.of();
        }
    }

    public static String toJson(AiToolEvent event) {
        try {
            return MAPPER.writeValueAsString(event.toMap());
        } catch (Exception e) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("id", event.id());
            fallback.put("name", event.name());
            fallback.put("label", event.label());
            fallback.put("status", event.status());
            try {
                return MAPPER.writeValueAsString(fallback);
            } catch (Exception ignored) {
                return "{\"status\":\"" + event.status() + "\"}";
            }
        }
    }

    public static String truncateError(String message) {
        return truncate(message);
    }

    private static void putText(Map<String, Object> row, JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value != null && !value.isNull() && StringUtils.hasText(value.asString())) {
            row.put(field, value.asString());
        }
    }

    private static String textField(String json, String field) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(json);
            JsonNode value = node.get(field);
            return value != null && !value.isNull() ? value.asString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        String compact = value.trim().replaceAll("\\s+", " ");
        if (compact.length() <= MAX_TEXT) {
            return compact;
        }
        return compact.substring(0, MAX_TEXT) + "…";
    }
}
