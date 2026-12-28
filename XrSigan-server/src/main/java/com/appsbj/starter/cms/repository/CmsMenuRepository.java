package com.appsbj.starter.cms.repository;

import com.appsbj.starter.cms.entity.CmsMenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CmsMenuRepository extends JpaRepository<CmsMenu, UUID> {

    Optional<CmsMenu> findByCodeAndStatusNot(String code, Integer deleted);
}
