package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.cms.dto.CmsBannerFormRequest;
import com.appsbj.sigan.cms.entity.CmsBanner;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsBannerService {

    Page<CmsBanner> searchForAdmin(String keyword, Integer statusFilter, String position, Pageable pageable);

    List<CmsBanner> listForAdmin();

    List<CmsBanner> listPublishedByPosition(String position);

    Optional<CmsBanner> findActiveById(UUID id);

    CmsBanner create(CmsBannerFormRequest request);

    CmsBanner update(UUID id, CmsBannerFormRequest request);

    void delete(UUID id);

    void enable(UUID id);

    void disable(UUID id);
}
