package com.appsbj.starter.ai.repository;

import com.appsbj.starter.ai.entity.AiKnowledgeFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AiKnowledgeFileRepository extends JpaRepository<AiKnowledgeFile, UUID> {

    List<AiKnowledgeFile> findAllByOrderByCreatedAtDesc();

    List<AiKnowledgeFile> findByLibraryIdOrderByCreatedAtDesc(UUID libraryId);

    long countByLibraryId(UUID libraryId);

    long countByLibraryIdAndSourceUrlIsNull(UUID libraryId);

    long countByLibraryIdAndSourceUrlIsNotNull(UUID libraryId);

    @Query("""
            SELECT f FROM AiKnowledgeFile f
            WHERE (:libraryId IS NULL OR f.libraryId = :libraryId)
              AND (
                    :origin = 'all'
                 OR (:origin = 'upload' AND f.sourceUrl IS NULL)
                 OR (:origin = 'url' AND f.sourceUrl IS NOT NULL)
              )
              AND (:keyword IS NULL OR :keyword = ''
                OR LOWER(f.originalName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(f.uploadedBy, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(f.tags, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(COALESCE(f.sourceUrl, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:tag IS NULL OR :tag = ''
                OR CONCAT(',', COALESCE(f.tags, ''), ',') LIKE CONCAT('%,', :tag, ',%'))
            """)
    Page<AiKnowledgeFile> search(@Param("libraryId") UUID libraryId,
                                 @Param("keyword") String keyword,
                                 @Param("tag") String tag,
                                 @Param("origin") String origin,
                                 Pageable pageable);
}
