package com.appsbj.starter.ai.service;

import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 构建对话时的 RAG 元数据过滤（经 ChatClient advisors 按请求传入，避免 ThreadLocal/异步丢上下文）。
 * <p>
 * 标签在索引侧写成 {@code t_&lt;tag&gt;=true}，以便 SimpleVectorStore 用 EQ 做「任一标签命中」。
 */
public final class AiRagQueryContext {

    private AiRagQueryContext() {
    }

    public static String tagMetaKey(String tag) {
        if (!StringUtils.hasText(tag)) {
            return "t_";
        }
        String safe = tag.trim().replaceAll("[^\\p{L}\\p{N}_\\-]", "_");
        if (safe.length() > 60) {
            safe = safe.substring(0, 60);
        }
        return "t_" + safe;
    }

    /**
     * @param libraryId 可选；空则不限库
     * @param tags      可选；非空时为「任一标签」OR
     */
    public static Filter.Expression buildFilter(String libraryId, List<String> tags) {
        List<String> normalized = tags == null
                ? List.of()
                : AiKnowledgeTagUtils.parseTags(String.join(",", tags));
        List<Filter.Expression> parts = new ArrayList<>();
        if (StringUtils.hasText(libraryId)) {
            parts.add(new Filter.Expression(
                    Filter.ExpressionType.EQ,
                    new Filter.Key("libraryId"),
                    new Filter.Value(libraryId.trim())));
        }
        if (!normalized.isEmpty()) {
            Filter.Expression tagExpr = null;
            for (String tag : normalized) {
                Filter.Expression one = new Filter.Expression(
                        Filter.ExpressionType.EQ,
                        new Filter.Key(tagMetaKey(tag)),
                        new Filter.Value(Boolean.TRUE));
                tagExpr = tagExpr == null
                        ? one
                        : new Filter.Expression(Filter.ExpressionType.OR, tagExpr, one);
            }
            if (tagExpr != null) {
                parts.add(tagExpr);
            }
        }
        if (parts.isEmpty()) {
            return null;
        }
        Filter.Expression expr = parts.get(0);
        for (int i = 1; i < parts.size(); i++) {
            expr = new Filter.Expression(Filter.ExpressionType.AND, expr, parts.get(i));
        }
        return expr;
    }
}
