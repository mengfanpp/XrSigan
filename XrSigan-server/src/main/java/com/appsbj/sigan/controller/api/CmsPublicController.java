package com.appsbj.sigan.controller.api;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.appsbj.sigan.cms.entity.CmsArticle;
import com.appsbj.sigan.cms.entity.CmsBanner;
import com.appsbj.sigan.cms.entity.CmsFaq;
import com.appsbj.sigan.cms.entity.CmsPage;
import com.appsbj.sigan.cms.model.CmsSiteSettings;
import com.appsbj.sigan.cms.service.CmsArticleService;
import com.appsbj.sigan.cms.service.CmsBannerService;
import com.appsbj.sigan.cms.service.CmsFaqService;
import com.appsbj.sigan.cms.service.CmsPageService;
import com.appsbj.sigan.cms.service.CmsSafeUrl;
import com.appsbj.sigan.cms.service.CmsSiteSettingsService;
import com.appsbj.sigan.web.HtmlSanitize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CMS 公开只读接口，供小程序和独立官网使用。仅在 {@code app.cms.enabled=true} 时注册。
 */
@ConditionalOnCmsEnabled
@RestController
@RequestMapping("/api/v1/cms")
public class CmsPublicController {

    private static final int MAX_PAGE_SIZE = 50;

    @Autowired
    private CmsSiteSettingsService siteSettingsService;
    @Autowired
    private CmsBannerService bannerService;
    @Autowired
    private CmsArticleService articleService;
    @Autowired
    private CmsPageService pageService;
    @Autowired
    private CmsFaqService faqService;

    @GetMapping("/site")
    public ResponseEntity<ApiResponse<Map<String, Object>>> site() {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("siteName", site.getSiteName());
        data.put("slogan", site.getSlogan());
        data.put("logoUrl", site.getLogoUrl());
        data.put("companyName", site.getCompanyName());
        data.put("contactPhone", site.getContactPhone());
        data.put("contactEmail", site.getContactEmail());
        data.put("contactAddress", site.getContactAddress());
        data.put("contactWechat", site.getContactWechat());
        data.put("copyright", site.buildCopyrightText());
        data.put("icpNumber", site.getIcpNumber());
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/banners")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> banners(
            @RequestParam(required = false) String position) {
        List<Map<String, Object>> data = bannerService.listPublishedByPosition(position).stream()
                .map(this::bannerView)
                .toList();
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/articles")
    public ResponseEntity<ApiResponse<Map<String, Object>>> articles(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<CmsArticle> result = articleService.listPublished(
                normalizeCategory(category), PageRequest.of(safePage, safeSize));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", result.getContent().stream().map(this::articleSummary).toList());
        data.put("page", result.getNumber());
        data.put("size", result.getSize());
        data.put("total", result.getTotalElements());
        data.put("hasMore", result.hasNext());
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/articles/latest")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> latestArticles(
            @RequestParam(defaultValue = "5") int limit) {
        List<Map<String, Object>> data = articleService.listLatestPublished(limit).stream()
                .map(this::articleSummary)
                .toList();
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/articles/{slug}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> article(@PathVariable String slug) {
        CmsArticle article = articleService.findPublishedBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "文章不存在"));
        Map<String, Object> data = articleSummary(article);
        data.put("content", HtmlSanitize.content(article.getContent()));
        data.put("updatedAt", article.getUpdatedAt());
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/pages")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> pages() {
        List<Map<String, Object>> data = pageService.listPublished().stream()
                .map(this::pageSummary)
                .toList();
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/pages/{slug}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> page(@PathVariable String slug) {
        CmsPage page = pageService.findPublishedBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "页面不存在"));
        Map<String, Object> data = pageSummary(page);
        data.put("content", HtmlSanitize.content(page.getContent()));
        data.put("updatedAt", page.getUpdatedAt());
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/faqs")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> faqs() {
        List<Map<String, Object>> data = faqService.listPublished().stream()
                .map(this::faqView)
                .toList();
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    private Map<String, Object> bannerView(CmsBanner banner) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", banner.getId());
        data.put("title", banner.getTitle());
        data.put("imageUrl", banner.getImageUrl());
        data.put("linkUrl", CmsSafeUrl.safeOrEmpty(banner.getLinkUrl()));
        return data;
    }

    private Map<String, Object> articleSummary(CmsArticle article) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", article.getId());
        data.put("slug", article.getSlug());
        data.put("title", article.getTitle());
        data.put("summary", article.getSummary());
        data.put("coverImageUrl", article.getCoverImageUrl());
        data.put("category", article.getCategory());
        data.put("categoryLabel", article.resolveCategoryLabel());
        data.put("author", article.getAuthor());
        data.put("publishedAt", article.getPublishedAt());
        return data;
    }

    private Map<String, Object> pageSummary(CmsPage page) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("slug", page.getSlug());
        data.put("title", page.getTitle());
        data.put("pageType", page.getPageType());
        data.put("sortOrder", page.getSortOrder());
        return data;
    }

    private Map<String, Object> faqView(CmsFaq faq) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", faq.getId());
        data.put("question", faq.getQuestion());
        data.put("answer", HtmlSanitize.content(faq.getAnswer()));
        data.put("category", faq.getCategory());
        return data;
    }

    private static String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        String normalized = category.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case CmsArticle.CATEGORY_NEWS, CmsArticle.CATEGORY_NOTICE, CmsArticle.CATEGORY_ARTICLE -> normalized;
            default -> throw ValidationException.format("无效的文章分类");
        };
    }
}
