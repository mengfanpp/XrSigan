package com.appsbj.starter.ai.service;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 单次对话请求内的 Tool 会话：进度事件、轨迹汇总、轮次上限、超时与审计。
 */
public final class AiToolCallSession {

    public static final String CONTEXT_KEY = "ai.tool.call.session";

    private static final ExecutorService TOOL_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "ai-tool");
        thread.setDaemon(true);
        return thread;
    });

    private final AiToolEventSink sink;
    private final AiToolAuditService auditService;
    private final int maxRounds;
    private final long timeoutMs;
    private final UUID userId;
    private final UUID conversationId;
    private final String username;
    private final String ipAddress;
    private final String userAgent;
    private final AtomicInteger rounds = new AtomicInteger();
    private final List<AiToolEvent> traces = new ArrayList<>();

    public AiToolCallSession(AiToolEventSink sink,
                             AiToolAuditService auditService,
                             int maxRounds,
                             long timeoutMs,
                             UUID userId,
                             UUID conversationId,
                             String username,
                             String ipAddress,
                             String userAgent) {
        this.sink = sink;
        this.auditService = auditService;
        this.maxRounds = Math.max(1, maxRounds);
        this.timeoutMs = Math.max(1_000L, timeoutMs);
        this.userId = userId;
        this.conversationId = conversationId;
        this.username = username;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    public static AiToolCallSession from(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object raw = toolContext.getContext().get(CONTEXT_KEY);
        return raw instanceof AiToolCallSession session ? session : null;
    }

    public Map<String, Object> toToolContextMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put(CONTEXT_KEY, this);
        if (sink != null) {
            data.put(AiToolEventSink.CONTEXT_KEY, sink);
        }
        return data;
    }

    public String execute(ToolCallback delegate, String toolInput, ToolContext toolContext) {
        String name = delegate.getToolDefinition() != null ? delegate.getToolDefinition().name() : "tool";
        String id = UUID.randomUUID().toString();
        String label = AiToolEventSupport.label(name);
        String arguments = AiToolEventSupport.displayArguments(name, toolInput);
        int round = rounds.incrementAndGet();
        if (round > maxRounds) {
            AiToolEvent error = new AiToolEvent(
                    id, name, label, AiToolEvent.STATUS_ERROR, arguments, null,
                    "已达到本轮工具调用上限（" + maxRounds + "）");
            emit(error);
            audit(error, 0L);
            return "{\"error\":\"已达到本轮工具调用上限，请基于已查到的事实作答，不要继续调用工具。\"}";
        }

        emit(new AiToolEvent(id, name, label, AiToolEvent.STATUS_START, arguments, null, null));
        long started = System.currentTimeMillis();
        Future<String> future = TOOL_EXECUTOR.submit(callTask(delegate, toolInput, toolContext));
        try {
            String result = future.get(timeoutMs, TimeUnit.MILLISECONDS);
            long duration = System.currentTimeMillis() - started;
            AiToolEvent end = new AiToolEvent(
                    id, name, label, AiToolEvent.STATUS_END, arguments,
                    AiToolEventSupport.summarizeResult(name, toolInput, result), null);
            emit(end);
            audit(end, duration);
            return result;
        } catch (TimeoutException e) {
            future.cancel(true);
            long duration = System.currentTimeMillis() - started;
            AiToolEvent error = new AiToolEvent(
                    id, name, label, AiToolEvent.STATUS_ERROR, arguments, null,
                    "工具执行超时（" + timeoutMs + "ms）");
            emit(error);
            audit(error, duration);
            return "{\"error\":\"工具执行超时，请根据已有信息回答或稍后重试。\"}";
        } catch (Exception e) {
            future.cancel(true);
            long duration = System.currentTimeMillis() - started;
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            String message = cause.getMessage() != null ? cause.getMessage() : "工具执行失败";
            AiToolEvent error = new AiToolEvent(
                    id, name, label, AiToolEvent.STATUS_ERROR, arguments, null,
                    AiToolEventSupport.truncateError(message));
            emit(error);
            audit(error, duration);
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(message, cause);
        }
    }

    public synchronized String tracesJson() {
        return AiToolEventSupport.toJson(snapshot());
    }

    public synchronized List<Map<String, Object>> tracesMaps() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AiToolEvent event : snapshot()) {
            rows.add(event.toMap());
        }
        return rows;
    }

    private List<AiToolEvent> snapshot() {
        return new ArrayList<>(traces);
    }

    private synchronized void emit(AiToolEvent event) {
        merge(event);
        if (sink == null) {
            return;
        }
        try {
            sink.emit(event);
        } catch (Exception ignored) {
            // 展示失败不影响工具本身
        }
    }

    private void merge(AiToolEvent event) {
        for (int i = 0; i < traces.size(); i++) {
            if (event.id().equals(traces.get(i).id())) {
                traces.set(i, event);
                return;
            }
        }
        traces.add(event);
    }

    private void audit(AiToolEvent event, long durationMs) {
        if (auditService == null) {
            return;
        }
        auditService.record(userId, conversationId, username, ipAddress, userAgent, event, durationMs);
    }

    private static Callable<String> callTask(ToolCallback delegate, String toolInput, ToolContext toolContext) {
        return () -> delegate.call(toolInput, toolContext);
    }
}
