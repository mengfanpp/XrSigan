package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsLinkFormRequest;
import com.appsbj.starter.cms.entity.CmsLink;
import com.appsbj.starter.cms.service.CmsLinkService;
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
@RequestMapping("/api/v1/admin/cms/links")
public class AdminCmsLinkController {

    @Autowired private CmsLinkService linkService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        AdminApiSupport.require(permissionService, "cms-links", "list");
        Page<CmsLink> result = linkService.searchForAdmin(keyword, status, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("获取成功", result.map(this::toDto)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-links", "read");
        return linkService.findActiveById(id)
                .<ResponseEntity<ApiResponse<Map<String, Object>>>>map(e ->
                        ResponseEntity.ok(ApiResponse.success("获取成功", toDto(e))))
                .orElseGet(() -> ResponseEntity.ok(ApiResponse.error("链接不存在")));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CmsLinkFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-links", "create");
        try {
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDto(linkService.create(request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> update(
            @PathVariable UUID id, @Valid @RequestBody CmsLinkFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-links", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDto(linkService.update(id, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-links", "delete");
        try {
            linkService.delete(id);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<Void>> enable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-links", "update");
        try {
            linkService.enable(id);
            return ResponseEntity.ok(ApiResponse.success("已启用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-links", "update");
        try {
            linkService.disable(id);
            return ResponseEntity.ok(ApiResponse.success("已禁用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> toDto(CmsLink e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("name", e.getName());
        m.put("url", e.getUrl());
        m.put("logoUrl", e.getLogoUrl());
        m.put("description", e.getDescription());
        m.put("sortOrder", e.getSortOrder());
        m.put("status", e.getStatus());
        m.put("updatedAt", e.getUpdatedAt());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }
}
