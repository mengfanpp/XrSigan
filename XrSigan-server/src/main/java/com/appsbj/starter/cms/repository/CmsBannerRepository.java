package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsBanner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsBannerRepository extends JpaRepository<CmsBanner, UUID> {

    @Query("""
            SELECT b FROM CmsBanner b
            WHERE b.status <> :deleted
            ORDER BY b.sortOrder ASC, b.updatedAt DESC
            """)
    List<CmsBanner> findAllActive(@Param("deleted") Integer deleted);

    @Query("""
            SELECT b FROM CmsBanner b
            WHERE b.status = 0 AND b.position = :position
            ORDER BY b.sortOrder ASC, b.updatedAt DESC
            """)
    List<CmsBanner> findPublishedByPosition(@Param("position") String position);

    Optional<CmsBanner> findByIdAndStatusNot(UUID id, Integer deleted);

    @Query("""
            SELECT b FROM CmsBanner b
            WHERE b.status <> :deleted
            AND (:pattern IS NULL OR LOWER(b.title) LIKE :pattern OR LOWER(b.linkUrl) LIKE :pattern)
            AND (:st IS NULL OR b.status = :st)
            AND (:position IS NULL OR b.position = :position)
            ORDER BY b.sortOrder ASC, b.updatedAt DESC
            """)
    Page<CmsBanner> search(
            @Param("pattern") String pattern,
            @Param("deleted") Integer deleted,
            @Param("st") Integer statusFilter,
            @Param("position") String position,
            Pageable pageable);
}
