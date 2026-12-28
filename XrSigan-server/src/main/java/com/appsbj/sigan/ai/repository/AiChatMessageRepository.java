package com.appsbj.sigan.ai.repository;

import com.appsbj.sigan.ai.entity.AiChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AiChatMessageRepository extends JpaRepository<AiChatMessage, UUID> {

    List<AiChatMessage> findByConversationIdAndStatusNotOrderByCreatedAtAsc(UUID conversationId, Integer deleted);

    void deleteByConversationId(UUID conversationId);
}
