package com.appsbj.starter.ai.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 知识库标签工具：存储为逗号分隔，向量 metadata 用 List。
 */
public final class AiKnowledgeTagUtils {

    private AiKnowledgeTagUtils() {
    }

    public static List<String> parseTags(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        Set<String> tags = new LinkedHashSet<>();
        for (String part : raw.split("[,，;；\\s]+")) {
            String t = part.trim();
            if (!t.isEmpty() && t.length() <= 40) {
                tags.add(t);
            }
        }
        return new ArrayList<>(tags);
    }

    public static String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        return parseTags(String.join(",", tags)).stream().collect(Collectors.joining(","));
    }

    public static String joinTags(String... tags) {
        if (tags == null || tags.length == 0) {
            return null;
        }
        return joinTags(Arrays.asList(tags));
    }

    public static boolean isAllowedExtension(String ext) {
        if (ext == null || ext.isBlank()) {
            return false;
        }
        String e = ext.toLowerCase(Locale.ROOT);
        if (e.startsWith(".")) {
            e = e.substring(1);
        }
        return Set.of("md", "txt", "pdf", "doc", "docx", "xls", "xlsx").contains(e);
    }

    public static String normalizeExt(String filename) {
        if (filename == null) {
            return "";
        }
        int i = filename.lastIndexOf('.');
        if (i < 0 || i == filename.length() - 1) {
            return "";
        }
        return filename.substring(i + 1).toLowerCase(Locale.ROOT);
    }
}
