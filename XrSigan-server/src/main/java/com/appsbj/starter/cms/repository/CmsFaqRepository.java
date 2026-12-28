package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsFaq;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CmsFaqRepository extends JpaRepository<CmsFaq, UUID> {

    @Query("""
            SELECT f FROM CmsFaq f
            WHERE f.status <> :deleted
            AND (:pattern IS NULL OR LOWER(f.question) LIKE :pattern OR LOWER(f.category) LIKE :pattern)
            AND (:st IS NULL OR f.status = :st)
            ORDER BY f.sortOrder ASC, f.updatedAt DESC
            """)
    Page<CmsFaq> search(
            @Param("pattern") String pattern,
            @Param("deleted") Integer deleted,
            @Param("st") Integer statusFilter,
            Pageable pageable);

    @Query("""
            SELECT f FROM CmsFaq f
            WHERE f.status = 0
            ORDER BY f.sortOrder ASC, f.createdAt ASC
            """)
    List<CmsFaq> findAllPublished();
}
