package com.appsbj.starter.cms.service;

import com.appsbj.starter.cms.dto.CmsLinkFormRequest;
import com.appsbj.starter.cms.entity.CmsLink;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsLinkService {

    Page<CmsLink> searchForAdmin(String keyword, Integer statusFilter, Pageable pageable);

    List<CmsLink> listForAdmin();

    List<CmsLink> listPublished();

    Optional<CmsLink> findActiveById(UUID id);

    CmsLink create(CmsLinkFormRequest request);

    CmsLink update(UUID id, CmsLinkFormRequest request);

    void delete(UUID id);

    void enable(UUID id);

    void disable(UUID id);
}
