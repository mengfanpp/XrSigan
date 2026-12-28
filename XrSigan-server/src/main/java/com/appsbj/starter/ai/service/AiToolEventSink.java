package com.appsbj.starter.ai.service;

import org.springframework.ai.chat.model.ToolContext;

/**
 * 当前对话请求的 Tool 事件出口。通过 {@link ToolContext} 传入，避免并发会话互相串事件。
 */
@FunctionalInterface
public interface AiToolEventSink {

    String CONTEXT_KEY = "ai.tool.event.sink";

    void emit(AiToolEvent event);

    static AiToolEventSink from(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object raw = toolContext.getContext().get(CONTEXT_KEY);
        return raw instanceof AiToolEventSink sink ? sink : null;
    }
}
