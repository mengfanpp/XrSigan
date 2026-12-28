package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsPageFormRequest;
import com.appsbj.starter.cms.entity.CmsPage;
import com.appsbj.starter.cms.service.CmsPageService;
import com.appsbj.starter.controller.api.admin.AdminApiSupport;
import com.appsbj.starter.user.service.PermissionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@ConditionalOnCmsEnabled
@RestController
@RequestMapping("/api/v1/admin/cms/pages")
public class AdminCmsPageController {

    @Autowired private CmsPageService pageService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String pageType) {
        AdminApiSupport.require(permissionService, "cms-pages", "list");
        Page<CmsPage> result = pageService.searchForAdmin(keyword, status, pageType, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("获取成功", result.map(this::toDto)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-pages", "read");
        return pageService.findActiveById(id)
                .<ResponseEntity<ApiResponse<Map<String, Object>>>>map(e ->
                        ResponseEntity.ok(ApiResponse.success("获取成功", toDto(e))))
                .orElseGet(() -> ResponseEntity.ok(ApiResponse.error("页面不存在")));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CmsPageFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-pages", "create");
        try {
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDto(pageService.create(request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> update(
            @PathVariable UUID id, @Valid @RequestBody CmsPageFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-pages", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDto(pageService.update(id, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-pages", "delete");
        try {
            pageService.delete(id);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<Void>> enable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-pages", "update");
        try {
            pageService.enable(id);
            return ResponseEntity.ok(ApiResponse.success("已启用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-pages", "update");
        try {
            pageService.disable(id);
            return ResponseEntity.ok(ApiResponse.success("已禁用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> toDto(CmsPage e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("slug", e.getSlug());
        m.put("title", e.getTitle());
        m.put("content", e.getContent());
        m.put("pageType", e.getPageType());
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
