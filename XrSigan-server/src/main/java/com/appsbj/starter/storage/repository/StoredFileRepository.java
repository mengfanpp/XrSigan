package com.appsbj.starter.storage.repository;

import com.appsbj.starter.storage.entity.StoredFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StoredFileRepository extends JpaRepository<StoredFile, UUID> {

    Optional<StoredFile> findByIdAndStatusNot(UUID id, Integer deleted);

    @Query("""
            SELECT f FROM StoredFile f
            WHERE f.status <> :deleted
            AND (:pattern IS NULL OR LOWER(f.originalName) LIKE :pattern)
            AND (:category IS NULL OR f.category = :category)
            AND (:storageType IS NULL OR f.storageType = :storageType)
            AND (:bizModule IS NULL OR f.bizModule = :bizModule)
            ORDER BY f.createdAt DESC
            """)
    Page<StoredFile> search(
            @Param("pattern") String pattern,
            @Param("deleted") Integer deleted,
            @Param("category") String category,
            @Param("storageType") String storageType,
            @Param("bizModule") String bizModule,
            Pageable pageable);
}
