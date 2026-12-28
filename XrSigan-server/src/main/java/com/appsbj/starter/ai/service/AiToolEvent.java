package com.appsbj.starter.ai.service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 一次 Tool 调用的进度事件，经 SSE {@code tool} 推给对话页。
 */
public record AiToolEvent(
        String id,
        String name,
        String label,
        String status,
        String arguments,
        String summary,
        String error
) {
    public static final String STATUS_START = "start";
    public static final String STATUS_END = "end";
    public static final String STATUS_ERROR = "error";

    public Map<String, Object> toMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("name", name);
        data.put("label", label);
        data.put("status", status);
        if (arguments != null && !arguments.isBlank()) {
            data.put("arguments", arguments);
        }
        if (summary != null && !summary.isBlank()) {
            data.put("summary", summary);
        }
        if (error != null && !error.isBlank()) {
            data.put("error", error);
        }
        return data;
    }
}
