package com.appsbj.starter.cms.service;

import com.appsbj.starter.cms.dto.CmsPageFormRequest;
import com.appsbj.starter.cms.entity.CmsPage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsPageService {

    Page<CmsPage> searchForAdmin(String keyword, Integer statusFilter, String pageType, Pageable pageable);

    Optional<CmsPage> findActiveById(UUID id);

    Optional<CmsPage> findPublishedBySlug(String slug);

    List<CmsPage> listPublished();

    CmsPage create(CmsPageFormRequest request);

    CmsPage update(UUID id, CmsPageFormRequest request);

    void delete(UUID id);

    void enable(UUID id);

    void disable(UUID id);
}
