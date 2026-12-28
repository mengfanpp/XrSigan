package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsPage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsPageRepository extends JpaRepository<CmsPage, UUID> {

    Optional<CmsPage> findBySlugAndStatusNot(String slug, Integer deleted);

    @Query("""
            SELECT p FROM CmsPage p
            WHERE p.status <> :deleted
            AND (:pattern IS NULL OR LOWER(p.title) LIKE :pattern OR LOWER(p.slug) LIKE :pattern)
            AND (:st IS NULL OR p.status = :st)
            AND (:pageType IS NULL OR p.pageType = :pageType)
            ORDER BY p.sortOrder ASC, p.updatedAt DESC
            """)
    Page<CmsPage> search(
            @Param("pattern") String pattern,
            @Param("deleted") Integer deleted,
            @Param("st") Integer statusFilter,
            @Param("pageType") String pageType,
            Pageable pageable);

    @Query("""
            SELECT p FROM CmsPage p
            WHERE p.status = 0
            ORDER BY p.sortOrder ASC, p.title ASC
            """)
    List<CmsPage> findAllPublished();
}
