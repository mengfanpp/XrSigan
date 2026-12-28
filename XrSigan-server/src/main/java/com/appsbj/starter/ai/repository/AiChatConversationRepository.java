package com.appsbj.starter.ai.repository;

import com.appsbj.starter.ai.entity.AiChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AiChatConversationRepository extends JpaRepository<AiChatConversation, UUID> {

    List<AiChatConversation> findByUsernameAndStatusNotOrderByUpdatedAtDesc(String username, Integer deleted);

    Optional<AiChatConversation> findByIdAndUsernameAndStatusNot(UUID id, String username, Integer deleted);
}
