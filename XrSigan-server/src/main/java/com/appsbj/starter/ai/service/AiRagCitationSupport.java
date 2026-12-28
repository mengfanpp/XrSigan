package com.appsbj.starter.ai.service;

import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 从 RAG advisor 上下文提取去重后的引用来源，供对话页展示。
 */
public final class AiRagCitationSupport {

    private static final ObjectMapper MAPPER = JsonMapper.shared();

    private AiRagCitationSupport() {
    }

    public record Citation(String title, String source, String libraryId, String fileExt) {
        public Map<String, Object> toMap() {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("title", title);
            if (StringUtils.hasText(source)) {
                data.put("source", source);
            }
            if (StringUtils.hasText(libraryId)) {
                data.put("libraryId", libraryId);
            }
            if (StringUtils.hasText(fileExt)) {
                data.put("fileExt", fileExt);
            }
            return data;
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Citation> fromAdvisorContext(Map<String, Object> context) {
        if (context == null || context.isEmpty()) {
            return List.of();
        }
        Object raw = context.get(RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT);
        return fromDocumentsRaw(raw);
    }

    public static List<Citation> fromChatResponse(ChatResponse chatResponse) {
        if (chatResponse == null || chatResponse.getMetadata() == null) {
            return List.of();
        }
        Object raw = chatResponse.getMetadata().get(RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT);
        return fromDocumentsRaw(raw);
    }

    private static List<Citation> fromDocumentsRaw(Object raw) {
        if (!(raw instanceof List<?> list) || list.isEmpty()) {
            return List.of();
        }
        Set<String> seen = new LinkedHashSet<>();
        List<Citation> citations = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Document doc)) {
                continue;
            }
            Citation citation = fromDocument(doc);
            String key = citation.source() != null ? citation.source() : citation.title();
            if (!StringUtils.hasText(key) || !seen.add(key)) {
                continue;
            }
            citations.add(citation);
        }
        return citations;
    }

    public static Citation fromDocument(Document doc) {
        Map<String, Object> meta = doc.getMetadata() != null ? doc.getMetadata() : Map.of();
        String originalName = stringMeta(meta, "originalName");
        String source = stringMeta(meta, "source");
        String libraryId = stringMeta(meta, "libraryId");
        String fileExt = stringMeta(meta, "fileExt");
        String title = StringUtils.hasText(originalName)
                ? originalName
                : (StringUtils.hasText(source) ? filenameOf(source) : "未知来源");
        return new Citation(title, source, libraryId, fileExt);
    }

    public static String toJson(List<Citation> citations) {
        if (citations == null || citations.isEmpty()) {
            return null;
        }
        try {
            List<Map<String, Object>> rows = new ArrayList<>(citations.size());
            for (Citation citation : citations) {
                rows.add(citation.toMap());
            }
            return MAPPER.writeValueAsString(rows);
        } catch (Exception e) {
            return null;
        }
    }

    public static List<Map<String, Object>> parseJsonToMaps(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            JsonNode root = MAPPER.readTree(json);
            if (!root.isArray()) {
                return List.of();
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            for (JsonNode node : root) {
                Map<String, Object> row = new LinkedHashMap<>();
                if (node.hasNonNull("title")) {
                    row.put("title", node.get("title").asString());
                }
                if (node.hasNonNull("source")) {
                    row.put("source", node.get("source").asString());
                }
                if (node.hasNonNull("libraryId")) {
                    row.put("libraryId", node.get("libraryId").asString());
                }
                if (node.hasNonNull("fileExt")) {
                    row.put("fileExt", node.get("fileExt").asString());
                }
                if (!row.isEmpty()) {
                    rows.add(row);
                }
            }
            return rows;
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String stringMeta(Map<String, Object> meta, String key) {
        Object value = meta.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private static String filenameOf(String source) {
        try {
            if (source.startsWith("classpath:")) {
                String rest = source.substring("classpath:".length());
                int slash = Math.max(rest.lastIndexOf('/'), rest.lastIndexOf('\\'));
                return slash >= 0 ? rest.substring(slash + 1) : rest;
            }
            return Paths.get(source).getFileName().toString();
        } catch (Exception e) {
            return source;
        }
    }
}
