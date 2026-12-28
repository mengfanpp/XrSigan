package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsMenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CmsMenuItemRepository extends JpaRepository<CmsMenuItem, UUID> {

    @Query("""
            SELECT i FROM CmsMenuItem i
            WHERE i.menuId = :menuId AND i.status <> :deleted
            ORDER BY i.sortOrder ASC, i.createdAt ASC
            """)
    List<CmsMenuItem> findByMenuId(@Param("menuId") UUID menuId, @Param("deleted") Integer deleted);

    @Query("""
            SELECT i FROM CmsMenuItem i
            WHERE i.menuId = :menuId AND i.status <> :deleted
            AND i.visible = true AND i.status = 0
            ORDER BY i.sortOrder ASC, i.createdAt ASC
            """)
    List<CmsMenuItem> findVisibleByMenuId(@Param("menuId") UUID menuId, @Param("deleted") Integer deleted);
}
