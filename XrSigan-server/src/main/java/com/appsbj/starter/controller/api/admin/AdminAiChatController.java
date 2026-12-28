package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.ai.entity.AiChatConversation;
import com.appsbj.starter.ai.entity.AiChatMessage;
import com.appsbj.starter.ai.service.AiAgentProfile;
import com.appsbj.starter.ai.service.AiChatContextService;
import com.appsbj.starter.ai.service.AiChatHistoryService;
import com.appsbj.starter.ai.service.AiProviderSettings;
import com.appsbj.starter.ai.service.AiRagCitationSupport;
import com.appsbj.starter.ai.service.AiRagQueryContext;
import com.appsbj.starter.ai.service.AiRuntimeHolder;
import com.appsbj.starter.ai.service.AiToolCallSession;
import com.appsbj.starter.ai.service.AiToolCallSupport;
import com.appsbj.starter.ai.service.AiToolEventSink;
import com.appsbj.starter.ai.service.AiToolEventSupport;
import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.dto.admin.AdminAiChatRequest;
import com.appsbj.starter.user.service.PermissionService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Spring AI ChatClient spike：需登录 + ai.chat 权限。
 * <p>
 * 对话页用 {@code /chat/stream}（SSE）边生成边推；{@code /chat} 仍返回整段，便于排查。
 * 会话按登录用户落库，重开页面可继续。流式响应可带 {@code sources} 事件展示 RAG 引用，
 * 以及 {@code tool} 事件展示运维 Agent 正在调用的只读工具。
 */
@RestController
@RequestMapping("/api/v1/admin/ai")
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AdminAiChatController {

    private static final Logger log = LoggerFactory.getLogger(AdminAiChatController.class);
    private static final long STREAM_TIMEOUT_MS = 180_000L;

    private final AiRuntimeHolder runtimeHolder;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private AiChatHistoryService historyService;

    @Autowired
    private AiChatContextService contextService;

    @Autowired
    private AiToolCallSupport toolCallSupport;

    public AdminAiChatController(AiRuntimeHolder runtimeHolder) {
        this.runtimeHolder = runtimeHolder;
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listConversations() {
        AdminApiSupport.require(permissionService, "ai", "chat");
        String username = AdminApiSupport.currentUsername();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AiChatConversation conversation : historyService.listMine(username)) {
            rows.add(toConversationSummary(conversation));
        }
        return ResponseEntity.ok(ApiResponse.success("ok", rows));
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getConversation(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "ai", "chat");
        String username = AdminApiSupport.currentUsername();
        AiChatConversation conversation = historyService.requireMine(username, id);
        Map<String, Object> data = toConversationSummary(conversation);
        List<Map<String, Object>> messages = new ArrayList<>();
        for (AiChatMessage message : historyService.listMessages(conversation.getId())) {
            messages.add(toMessageDto(message));
        }
        data.put("messages", messages);
        return ResponseEntity.ok(ApiResponse.success("ok", data));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "ai", "chat");
        historyService.deleteMine(AdminApiSupport.currentUsername(), id);
        return ResponseEntity.ok(ApiResponse.success("已删除", null));
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<Map<String, Object>>> chat(@Valid @RequestBody AdminAiChatRequest request) {
        AdminApiSupport.require(permissionService, "ai", "chat");
        String username = AdminApiSupport.currentUsername();
        String text = request.getMessage().trim();
        String profile = resolveProfile(request);
        ChatClient chatClient = runtimeHolder.chatClient(profile);
        if (chatClient == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.error(chatClientMissingMessage()));
        }
        AiChatConversation conversation = historyService.resolveForChat(
                username, request.getConversationId(), text, profile);
        List<Message> history = contextService.preparePrompt(conversation);
        historyService.append(conversation.getId(), AiChatMessage.ROLE_USER, text);

        var spec = applyRagFilter(chatClient.prompt(), request);
        AiToolCallSession toolSession = toolCallSupport.open(username, conversation.getId(), null);
        spec = spec.toolContext(toolSession.toToolContextMap());
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }
        ChatClientResponse clientResponse = spec.user(text).call().chatClientResponse();
        List<AiRagCitationSupport.Citation> citations =
                AiRagCitationSupport.fromAdvisorContext(clientResponse.context());
        String reply = extractText(clientResponse.chatResponse());
        String saved = reply != null ? reply : "";
        String sourcesJson = AiRagCitationSupport.toJson(citations);
        String toolsJson = toolSession.tracesJson();
        historyService.append(conversation.getId(), AiChatMessage.ROLE_ASSISTANT, saved, sourcesJson, toolsJson);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reply", saved);
        data.put("conversationId", conversation.getId().toString());
        data.put("agentProfile", AiAgentProfile.normalize(conversation.getAgentProfile()));
        data.put("sources", citations.stream().map(AiRagCitationSupport.Citation::toMap).toList());
        data.put("tools", toolSession.tracesMaps());
        return ResponseEntity.ok(ApiResponse.success("ok", data));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AdminAiChatRequest request,
                                HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        AdminApiSupport.require(permissionService, "ai", "chat");
        String profile = resolveProfile(request);
        ChatClient chatClient = runtimeHolder.chatClient(profile);
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        if (chatClient == null) {
            sendEvent(emitter, "error", chatClientMissingMessage());
            emitter.complete();
            return emitter;
        }

        String username = AdminApiSupport.currentUsername();
        String text = request.getMessage().trim();
        AiChatConversation conversation = historyService.resolveForChat(
                username, request.getConversationId(), text, profile);
        List<Message> history = contextService.preparePrompt(conversation);
        historyService.append(conversation.getId(), AiChatMessage.ROLE_USER, text);
        UUID conversationId = conversation.getId();
        sendEvent(emitter, "start", conversationId.toString());

        var spec = applyRagFilter(chatClient.prompt(), request);
        AiToolEventSink toolSink = event -> sendEvent(emitter, "tool", AiToolEventSupport.toJson(event));
        AiToolCallSession toolSession = toolCallSupport.open(username, conversationId, toolSink);
        spec = spec.toolContext(toolSession.toToolContextMap());
        if (!history.isEmpty()) {
            spec = spec.messages(history);
        }

        StringBuilder reply = new StringBuilder();
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicBoolean sourcesSent = new AtomicBoolean(false);
        AtomicReference<String> sourcesJsonRef = new AtomicReference<>();
        spec.user(text)
                .stream()
                .chatClientResponse()
                .subscribe(
                        clientResponse -> {
                            if (!sourcesSent.get()) {
                                List<AiRagCitationSupport.Citation> citations =
                                        AiRagCitationSupport.fromAdvisorContext(clientResponse.context());
                                if (citations.isEmpty()) {
                                    citations = AiRagCitationSupport.fromChatResponse(clientResponse.chatResponse());
                                }
                                if (!citations.isEmpty() && sourcesSent.compareAndSet(false, true)) {
                                    String json = AiRagCitationSupport.toJson(citations);
                                    sourcesJsonRef.set(json);
                                    sendEvent(emitter, "sources", json != null ? json : "[]");
                                }
                            }
                            String chunk = extractText(clientResponse.chatResponse());
                            if (chunk != null && !chunk.isEmpty()) {
                                reply.append(chunk);
                                sendEvent(emitter, "delta", chunk);
                            }
                        },
                        error -> {
                            if (completed.compareAndSet(false, true)) {
                                log.warn("AI 流式对话失败", error);
                                persistAssistant(conversationId, reply.toString(), sourcesJsonRef.get(), toolSession.tracesJson());
                                String msg = friendlyAiError(error);
                                sendEvent(emitter, "error", msg);
                                // 已通过 SSE 回传错误，避免 completeWithError 触发二次 /error 页面渲染
                                emitter.complete();
                            }
                        },
                        () -> {
                            if (completed.compareAndSet(false, true)) {
                                persistAssistant(conversationId, reply.toString(), sourcesJsonRef.get(), toolSession.tracesJson());
                                sendEvent(emitter, "done", conversationId.toString());
                                emitter.complete();
                            }
                        }
                );
        return emitter;
    }

    private void persistAssistant(UUID conversationId, String content, String sourcesJson, String toolsJson) {
        try {
            historyService.append(
                    conversationId,
                    AiChatMessage.ROLE_ASSISTANT,
                    content != null ? content : "",
                    sourcesJson,
                    toolsJson);
        } catch (Exception e) {
            log.warn("保存 AI 回复失败 conversationId={}", conversationId, e);
        }
    }

    private static String extractText(ChatResponse chatResponse) {
        if (chatResponse == null || chatResponse.getResult() == null) {
            return null;
        }
        Generation generation = chatResponse.getResult();
        if (generation.getOutput() == null) {
            return null;
        }
        return generation.getOutput().getText();
    }

    private static ChatClient.ChatClientRequestSpec applyRagFilter(
            ChatClient.ChatClientRequestSpec spec,
            AdminAiChatRequest request) {
        String libraryId = request.getLibraryId() != null ? request.getLibraryId().toString() : null;
        Filter.Expression filter = AiRagQueryContext.buildFilter(libraryId, request.getTags());
        if (filter == null) {
            return spec;
        }
        return spec.advisors(a -> a.param(VectorStoreDocumentRetriever.FILTER_EXPRESSION, filter));
    }

    private static Map<String, Object> toConversationSummary(AiChatConversation conversation) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", conversation.getId().toString());
        data.put("title", conversation.getTitle());
        data.put("updatedAt", conversation.getUpdatedAt());
        data.put("agentProfile", AiAgentProfile.normalize(conversation.getAgentProfile()));
        return data;
    }

    private String resolveProfile(AdminAiChatRequest request) {
        String stored = null;
        if (request.getConversationId() != null) {
            try {
                stored = historyService.requireMine(
                        AdminApiSupport.currentUsername(), request.getConversationId()).getAgentProfile();
            } catch (Exception ignored) {
                stored = null;
            }
        }
        AiProviderSettings settings = runtimeHolder.currentSettings();
        String fallback = settings != null ? settings.resolvedDefaultAgentProfile() : AiAgentProfile.ASSISTANT;
        return AiAgentProfile.resolve(request.getAgentProfile(), stored, fallback);
    }

    private static Map<String, Object> toMessageDto(AiChatMessage message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", message.getId().toString());
        data.put("role", message.getRole());
        data.put("content", message.getContent());
        data.put("createdAt", message.getCreatedAt());
        List<Map<String, Object>> sources = AiRagCitationSupport.parseJsonToMaps(message.getSourcesJson());
        if (!sources.isEmpty()) {
            data.put("sources", sources);
        }
        List<Map<String, Object>> tools = AiToolEventSupport.parseJsonToMaps(message.getToolsJson());
        if (!tools.isEmpty()) {
            data.put("tools", tools);
        }
        return data;
    }

    private static String chatClientMissingMessage() {
        return "ChatClient 未就绪：请在「AI 助手 → 配置」填写有效 API Key，或检查 YAML/环境变量 OPENAI_API_KEY";
    }

    private static String friendlyAiError(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String msg = root.getMessage() != null ? root.getMessage() : error.getMessage();
        if (msg == null || msg.isBlank()) {
            return "模型调用失败";
        }
        String lower = msg.toLowerCase();
        if (lower.contains("does not support tools") || lower.contains("support tools")) {
            return "当前对话模型不支持 Tool 调用（如 gemma3）。请到「AI 助手 → 配置」关闭「启用 Tool」，或改用 qwen2.5 等支持工具的模型。";
        }
        if ("Stream processing failed".equalsIgnoreCase(msg) && root != error && root.getMessage() != null) {
            return root.getMessage();
        }
        return msg;
    }

    private static void sendEvent(SseEmitter emitter, String name, String data) {
        synchronized (emitter) {
            try {
                emitter.send(SseEmitter.event().name(name).data(data != null ? data : ""));
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
        }
    }
}
