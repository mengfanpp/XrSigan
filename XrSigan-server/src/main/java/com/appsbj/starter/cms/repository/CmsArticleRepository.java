package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsArticle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsArticleRepository extends JpaRepository<CmsArticle, UUID> {

    Optional<CmsArticle> findBySlugAndStatusNot(String slug, Integer deleted);

    @Query("""
            SELECT a FROM CmsArticle a
            WHERE a.status <> :deleted
            AND (:pattern IS NULL OR LOWER(a.title) LIKE :pattern OR LOWER(a.slug) LIKE :pattern)
            AND (:st IS NULL OR a.status = :st)
            AND (:category IS NULL OR a.category = :category)
            ORDER BY a.publishedAt DESC, a.sortOrder ASC, a.updatedAt DESC
            """)
    Page<CmsArticle> search(
            @Param("pattern") String pattern,
            @Param("deleted") Integer deleted,
            @Param("st") Integer statusFilter,
            @Param("category") String category,
            Pageable pageable);

    @Query("""
            SELECT a FROM CmsArticle a
            WHERE a.status = 0
            AND (:category IS NULL OR a.category = :category)
            ORDER BY a.publishedAt DESC, a.sortOrder ASC, a.updatedAt DESC
            """)
    Page<CmsArticle> findPublished(@Param("category") String category, Pageable pageable);

    @Query("""
            SELECT a FROM CmsArticle a
            WHERE a.status = 0
            ORDER BY a.publishedAt DESC, a.sortOrder ASC, a.updatedAt DESC
            """)
    List<CmsArticle> findAllPublished();

    @Query("""
            SELECT a FROM CmsArticle a
            WHERE a.status = 0
            ORDER BY a.publishedAt DESC, a.sortOrder ASC, a.updatedAt DESC
            """)
    List<CmsArticle> findLatestPublished(Pageable pageable);
}
