package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.dto.CmsPageFormRequest;
import com.appsbj.starter.cms.entity.CmsPage;
import com.appsbj.starter.cms.repository.CmsPageRepository;
import com.appsbj.starter.cms.service.CmsPageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsPageServiceImpl implements CmsPageService {

    @Autowired
    private CmsPageRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Page<CmsPage> searchForAdmin(String keyword, Integer statusFilter, String pageType, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String pattern = kw == null ? null : "%" + kw.toLowerCase(Locale.ROOT) + "%";
        String type = pageType == null || pageType.isBlank() ? null : pageType.trim();
        return repository.search(pattern, BaseObj.DELETED, statusFilter, type, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsPage> findActiveById(UUID id) {
        return repository.findById(id).filter(p -> !BaseObj.DELETED.equals(p.getStatus()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsPage> findPublishedBySlug(String slug) {
        return repository.findBySlugAndStatusNot(slug, BaseObj.DELETED)
                .filter(p -> BaseObj.ENABLED.equals(p.getStatus()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsPage> listPublished() {
        return repository.findAllPublished();
    }

    @Override
    @Transactional
    public CmsPage create(CmsPageFormRequest request) {
        String slug = normalizeSlug(request.getSlug());
        if (repository.findBySlugAndStatusNot(slug, BaseObj.DELETED).isPresent()) {
            throw ValidationException.format("Slug 已存在: " + slug);
        }
        CmsPage page = new CmsPage();
        page.setSlug(slug);
        page.setPageType(CmsPage.TYPE_CUSTOM);
        page.setStatus(BaseObj.ENABLED);
        applyForm(page, request);
        return repository.save(page);
    }

    @Override
    @Transactional
    public CmsPage update(UUID id, CmsPageFormRequest request) {
        CmsPage page = findEntity(id);
        if (CmsPage.TYPE_SYSTEM.equals(page.getPageType())) {
            applyFormSystemSafe(page, request);
        } else {
            String slug = normalizeSlug(request.getSlug());
            repository.findBySlugAndStatusNot(slug, BaseObj.DELETED).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw ValidationException.format("Slug 已存在: " + slug);
                }
            });
            page.setSlug(slug);
            applyForm(page, request);
        }
        return repository.save(page);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        CmsPage page = findEntity(id);
        if (CmsPage.TYPE_SYSTEM.equals(page.getPageType())) {
            throw ValidationException.format("系统页面不可删除");
        }
        page.setStatus(BaseObj.DELETED);
        repository.save(page);
    }

    @Override
    @Transactional
    public void enable(UUID id) {
        CmsPage page = findEntity(id);
        page.setStatus(BaseObj.ENABLED);
        repository.save(page);
    }

    @Override
    @Transactional
    public void disable(UUID id) {
        CmsPage page = findEntity(id);
        page.setStatus(BaseObj.DISABLED);
        repository.save(page);
    }

    private CmsPage findEntity(UUID id) {
        return findActiveById(id).orElseThrow(() -> ValidationException.format("页面不存在"));
    }

    private void applyFormSystemSafe(CmsPage page, CmsPageFormRequest request) {
        applyForm(page, request);
    }

    private static void applyForm(CmsPage page, CmsPageFormRequest request) {
        String title = trim(request.getTitle());
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (title.isBlank()) {
            throw ValidationException.format("标题不能为空");
        }
        if (content.isBlank()) {
            throw ValidationException.format("内容不能为空");
        }
        page.setTitle(title);
        page.setContent(content);
        page.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        page.setSeoTitle(trim(request.getSeoTitle()));
        page.setSeoDescription(trim(request.getSeoDescription()));
        page.setSeoKeywords(trim(request.getSeoKeywords()));
        page.setOgImage(trim(request.getOgImage()));
        page.setNoIndex(Boolean.TRUE.equals(request.getNoIndex()));
    }

    private static String normalizeSlug(String slug) {
        String s = trim(slug).toLowerCase(Locale.ROOT);
        if (s.isBlank()) {
            throw ValidationException.format("Slug 不能为空");
        }
        if (!s.matches("[a-z0-9-]+")) {
            throw ValidationException.format("Slug 仅允许小写字母、数字和连字符");
        }
        return s;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
