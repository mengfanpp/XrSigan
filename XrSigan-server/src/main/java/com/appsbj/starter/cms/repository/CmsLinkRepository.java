package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsLink;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsLinkRepository extends JpaRepository<CmsLink, UUID> {

    @Query("""
            SELECT l FROM CmsLink l
            WHERE l.status = 0
            ORDER BY l.sortOrder ASC, l.createdAt ASC
            """)
    List<CmsLink> findAllPublished();

    @Query("""
            SELECT l FROM CmsLink l
            WHERE l.status <> :deleted
            ORDER BY l.sortOrder ASC, l.updatedAt DESC
            """)
    List<CmsLink> findAllActive(@Param("deleted") Integer deleted);

    Optional<CmsLink> findByIdAndStatusNot(UUID id, Integer deleted);

    @Query("""
            SELECT l FROM CmsLink l
            WHERE l.status <> :deleted
            AND (:pattern IS NULL OR LOWER(l.name) LIKE :pattern OR LOWER(l.url) LIKE :pattern)
            AND (:st IS NULL OR l.status = :st)
            ORDER BY l.sortOrder ASC, l.updatedAt DESC
            """)
    Page<CmsLink> search(
            @Param("pattern") String pattern,
            @Param("deleted") Integer deleted,
            @Param("st") Integer statusFilter,
            Pageable pageable);
}
