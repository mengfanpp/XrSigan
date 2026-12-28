package com.appsbj.starter.ai.repository;

import com.appsbj.starter.ai.entity.AiKnowledgeLibrary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AiKnowledgeLibraryRepository extends JpaRepository<AiKnowledgeLibrary, UUID> {

    Optional<AiKnowledgeLibrary> findByCode(String code);

    List<AiKnowledgeLibrary> findAllByOrderByCreatedAtAsc();

    boolean existsByCode(String code);
}
