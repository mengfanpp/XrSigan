package com.appsbj.starter.cms.service;

import com.appsbj.starter.cms.dto.CmsArticleFormRequest;
import com.appsbj.starter.cms.entity.CmsArticle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsArticleService {

    Page<CmsArticle> searchForAdmin(String keyword, Integer statusFilter, String category, Pageable pageable);

    Optional<CmsArticle> findActiveById(UUID id);

    Optional<CmsArticle> findPublishedBySlug(String slug);

    Page<CmsArticle> listPublished(String category, Pageable pageable);

    List<CmsArticle> listLatestPublished(int limit);

    List<CmsArticle> listAllPublished();

    CmsArticle create(CmsArticleFormRequest request);

    CmsArticle update(UUID id, CmsArticleFormRequest request);

    void delete(UUID id);

    void enable(UUID id);

    void disable(UUID id);
}
