package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.dto.CmsArticleFormRequest;
import com.appsbj.starter.cms.entity.CmsArticle;
import com.appsbj.starter.cms.repository.CmsArticleRepository;
import com.appsbj.starter.cms.service.CmsArticleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsArticleServiceImpl implements CmsArticleService {

    private static final Set<String> VALID_CATEGORIES = Set.of(
            CmsArticle.CATEGORY_NEWS,
            CmsArticle.CATEGORY_NOTICE,
            CmsArticle.CATEGORY_ARTICLE
    );

    @Autowired
    private CmsArticleRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Page<CmsArticle> searchForAdmin(String keyword, Integer statusFilter, String category, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String pattern = kw == null ? null : "%" + kw.toLowerCase(Locale.ROOT) + "%";
        String cat = normalizeCategoryFilter(category);
        return repository.search(pattern, BaseObj.DELETED, statusFilter, cat, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsArticle> findActiveById(UUID id) {
        return repository.findById(id).filter(a -> !BaseObj.DELETED.equals(a.getStatus()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsArticle> findPublishedBySlug(String slug) {
        return repository.findBySlugAndStatusNot(slug, BaseObj.DELETED)
                .filter(a -> BaseObj.ENABLED.equals(a.getStatus()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CmsArticle> listPublished(String category, Pageable pageable) {
        return repository.findPublished(normalizeCategoryFilter(category), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsArticle> listLatestPublished(int limit) {
        int size = limit <= 0 ? 6 : Math.min(limit, 20);
        return repository.findLatestPublished(PageRequest.of(0, size));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsArticle> listAllPublished() {
        return repository.findAllPublished();
    }

    @Override
    @Transactional
    public CmsArticle create(CmsArticleFormRequest request) {
        String slug = normalizeSlug(request.getSlug());
        if (repository.findBySlugAndStatusNot(slug, BaseObj.DELETED).isPresent()) {
            throw ValidationException.format("Slug 已存在: " + slug);
        }
        CmsArticle article = new CmsArticle();
        article.setSlug(slug);
        article.setStatus(BaseObj.ENABLED);
        applyForm(article, request);
        return repository.save(article);
    }

    @Override
    @Transactional
    public CmsArticle update(UUID id, CmsArticleFormRequest request) {
        CmsArticle article = findEntity(id);
        String slug = normalizeSlug(request.getSlug());
        repository.findBySlugAndStatusNot(slug, BaseObj.DELETED).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw ValidationException.format("Slug 已存在: " + slug);
            }
        });
        article.setSlug(slug);
        applyForm(article, request);
        return repository.save(article);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        CmsArticle article = findEntity(id);
        article.setStatus(BaseObj.DELETED);
        repository.save(article);
    }

    @Override
    @Transactional
    public void enable(UUID id) {
        CmsArticle article = findEntity(id);
        article.setStatus(BaseObj.ENABLED);
        repository.save(article);
    }

    @Override
    @Transactional
    public void disable(UUID id) {
        CmsArticle article = findEntity(id);
        article.setStatus(BaseObj.DISABLED);
        repository.save(article);
    }

    private CmsArticle findEntity(UUID id) {
        return findActiveById(id).orElseThrow(() -> ValidationException.format("文章不存在"));
    }

    private static void applyForm(CmsArticle article, CmsArticleFormRequest request) {
        String title = trim(request.getTitle());
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (title.isBlank()) {
            throw ValidationException.format("标题不能为空");
        }
        if (content.isBlank()) {
            throw ValidationException.format("内容不能为空");
        }
        article.setTitle(title);
        article.setSummary(trim(request.getSummary()));
        article.setContent(content);
        article.setCoverImageUrl(trim(request.getCoverImageUrl()));
        article.setCategory(normalizeCategory(request.getCategory()));
        article.setAuthor(trim(request.getAuthor()));
        article.setPublishedAt(request.getPublishedAt() != null ? request.getPublishedAt() : LocalDateTime.now());
        article.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        article.setSeoTitle(trim(request.getSeoTitle()));
        article.setSeoDescription(trim(request.getSeoDescription()));
        article.setSeoKeywords(trim(request.getSeoKeywords()));
        article.setOgImage(trim(request.getOgImage()));
        article.setNoIndex(Boolean.TRUE.equals(request.getNoIndex()));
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

    private static String normalizeCategory(String category) {
        String c = trim(category).toLowerCase(Locale.ROOT);
        if (!VALID_CATEGORIES.contains(c)) {
            throw ValidationException.format("无效的文章分类");
        }
        return c;
    }

    private static String normalizeCategoryFilter(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        String c = category.trim().toLowerCase(Locale.ROOT);
        return VALID_CATEGORIES.contains(c) ? c : null;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
