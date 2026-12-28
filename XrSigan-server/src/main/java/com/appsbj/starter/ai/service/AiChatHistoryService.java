package com.appsbj.starter.ai.service;

import com.appsbj.starter.ai.entity.AiChatConversation;
import com.appsbj.starter.ai.entity.AiChatMessage;
import com.appsbj.starter.ai.repository.AiChatConversationRepository;
import com.appsbj.starter.ai.repository.AiChatMessageRepository;
import com.appsbj.starter.base.entity.BaseObj;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiChatHistoryService {

    private static final int TITLE_MAX = 40;

    private final AiChatConversationRepository conversationRepository;
    private final AiChatMessageRepository messageRepository;

    public AiChatHistoryService(AiChatConversationRepository conversationRepository,
                                AiChatMessageRepository messageRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional(readOnly = true)
    public List<AiChatConversation> listMine(String username) {
        return conversationRepository.findByUsernameAndStatusNotOrderByUpdatedAtDesc(username, BaseObj.DELETED);
    }

    @Transactional(readOnly = true)
    public AiChatConversation requireMine(String username, UUID conversationId) {
        return conversationRepository.findByIdAndUsernameAndStatusNot(conversationId, username, BaseObj.DELETED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "会话不存在"));
    }

    @Transactional(readOnly = true)
    public List<AiChatMessage> listMessages(UUID conversationId) {
        return messageRepository.findByConversationIdAndStatusNotOrderByCreatedAtAsc(conversationId, BaseObj.DELETED);
    }

    @Transactional
    public AiChatConversation resolveForChat(String username, UUID conversationId, String firstUserMessage) {
        return resolveForChat(username, conversationId, firstUserMessage, null);
    }

    @Transactional
    public AiChatConversation resolveForChat(String username,
                                            UUID conversationId,
                                            String firstUserMessage,
                                            String agentProfile) {
        if (conversationId != null) {
            AiChatConversation existing = requireMine(username, conversationId);
            if (agentProfile != null && !agentProfile.isBlank()) {
                String normalized = AiAgentProfile.normalize(agentProfile);
                if (!normalized.equals(AiAgentProfile.normalize(existing.getAgentProfile()))) {
                    existing.setAgentProfile(normalized);
                    return conversationRepository.save(existing);
                }
            }
            return existing;
        }
        AiChatConversation created = new AiChatConversation();
        created.setUsername(username);
        created.setTitle(titleFrom(firstUserMessage));
        created.setAgentProfile(AiAgentProfile.normalize(agentProfile));
        created.setStatus(BaseObj.ENABLED);
        return conversationRepository.save(created);
    }

    @Transactional
    public AiChatMessage append(UUID conversationId, String role, String content) {
        return append(conversationId, role, content, null);
    }

    @Transactional
    public AiChatMessage append(UUID conversationId, String role, String content, String sourcesJson) {
        return append(conversationId, role, content, sourcesJson, null);
    }

    @Transactional
    public AiChatMessage append(UUID conversationId, String role, String content, String sourcesJson, String toolsJson) {
        AiChatMessage message = new AiChatMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content != null ? content : "");
        if (AiChatMessage.ROLE_ASSISTANT.equals(role) && sourcesJson != null && !sourcesJson.isBlank()) {
            message.setSourcesJson(sourcesJson);
        }
        if (AiChatMessage.ROLE_ASSISTANT.equals(role) && toolsJson != null && !toolsJson.isBlank()) {
            message.setToolsJson(toolsJson);
        }
        message.setStatus(BaseObj.ENABLED);
        AiChatMessage saved = messageRepository.save(message);
        conversationRepository.findById(conversationId).ifPresent(conversation -> {
            conversation.setUpdatedAt(java.time.LocalDateTime.now());
            conversationRepository.save(conversation);
        });
        return saved;
    }

    @Transactional
    public void deleteMine(String username, UUID conversationId) {
        AiChatConversation conversation = requireMine(username, conversationId);
        messageRepository.deleteByConversationId(conversation.getId());
        conversationRepository.delete(conversation);
    }

    public static String titleFrom(String message) {
        String compact = message == null ? "" : message.trim().replaceAll("\\s+", " ");
        if (compact.isEmpty()) {
            return "新对话";
        }
        return compact.length() <= TITLE_MAX ? compact : compact.substring(0, TITLE_MAX) + "…";
    }
}
