package com.appsbj.starter.ai.service;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/**
 * 包装业务 Tool：执行前后发进度事件，并走本轮会话的上限、超时、落库与审计。
 */
public final class AiObservingToolCallback implements ToolCallback {

    private final ToolCallback delegate;

    public AiObservingToolCallback(ToolCallback delegate) {
        this.delegate = delegate;
    }

    public static ToolCallback[] wrap(ToolCallback[] callbacks) {
        if (callbacks == null || callbacks.length == 0) {
            return callbacks;
        }
        ToolCallback[] wrapped = new ToolCallback[callbacks.length];
        for (int i = 0; i < callbacks.length; i++) {
            wrapped[i] = callbacks[i] instanceof AiObservingToolCallback
                    ? callbacks[i]
                    : new AiObservingToolCallback(callbacks[i]);
        }
        return wrapped;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return call(toolInput, null);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        AiToolCallSession session = AiToolCallSession.from(toolContext);
        if (session != null) {
            return session.execute(delegate, toolInput, toolContext);
        }
        AiToolEventSink sink = AiToolEventSink.from(toolContext);
        if (sink == null) {
            return delegate.call(toolInput, toolContext);
        }
        return new AiToolCallSession(sink, null, 8, 15_000L, null, null, null, null, null)
                .execute(delegate, toolInput, toolContext);
    }
}
