package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsArticleFormRequest;
import com.appsbj.starter.cms.entity.CmsArticle;
import com.appsbj.starter.cms.service.CmsArticleService;
import com.appsbj.starter.controller.api.admin.AdminApiSupport;
import com.appsbj.starter.user.service.PermissionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@ConditionalOnCmsEnabled
@RestController
@RequestMapping("/api/v1/admin/cms/articles")
public class AdminCmsArticleController {

    @Autowired private CmsArticleService articleService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String category) {
        AdminApiSupport.require(permissionService, "cms-articles", "list");
        Page<CmsArticle> result = articleService.searchForAdmin(
                keyword, status, category, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("获取成功", result.map(this::toDto)));
    }

    @GetMapping("/meta")
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "cms-articles", "list");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("categories", List.of(
                Map.of("value", CmsArticle.CATEGORY_NEWS, "label", "新闻"),
                Map.of("value", CmsArticle.CATEGORY_NOTICE, "label", "公告"),
                Map.of("value", CmsArticle.CATEGORY_ARTICLE, "label", "文章")));
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-articles", "read");
        return articleService.findActiveById(id)
                .<ResponseEntity<ApiResponse<Map<String, Object>>>>map(e ->
                        ResponseEntity.ok(ApiResponse.success("获取成功", toDto(e))))
                .orElseGet(() -> ResponseEntity.ok(ApiResponse.error("文章不存在")));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(
            @Valid @RequestBody CmsArticleFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-articles", "create");
        try {
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDto(articleService.create(request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> update(
            @PathVariable UUID id, @Valid @RequestBody CmsArticleFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-articles", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDto(articleService.update(id, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-articles", "delete");
        try {
            articleService.delete(id);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<Void>> enable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-articles", "update");
        try {
            articleService.enable(id);
            return ResponseEntity.ok(ApiResponse.success("已启用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-articles", "update");
        try {
            articleService.disable(id);
            return ResponseEntity.ok(ApiResponse.success("已禁用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> toDto(CmsArticle e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("slug", e.getSlug());
        m.put("title", e.getTitle());
        m.put("summary", e.getSummary());
        m.put("content", e.getContent());
        m.put("coverImageUrl", e.getCoverImageUrl());
        m.put("category", e.getCategory());
        m.put("categoryLabel", e.resolveCategoryLabel());
        m.put("author", e.getAuthor());
        m.put("publishedAt", e.getPublishedAt());
        m.put("sortOrder", e.getSortOrder());
        m.put("seoTitle", e.getSeoTitle());
        m.put("seoDescription", e.getSeoDescription());
        m.put("seoKeywords", e.getSeoKeywords());
        m.put("ogImage", e.getOgImage());
        m.put("noIndex", e.getNoIndex());
        m.put("status", e.getStatus());
        m.put("updatedAt", e.getUpdatedAt());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }
}
