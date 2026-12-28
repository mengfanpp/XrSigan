package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsBannerFormRequest;
import com.appsbj.starter.cms.entity.CmsBanner;
import com.appsbj.starter.cms.service.CmsBannerService;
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
@RequestMapping("/api/v1/admin/cms/banners")
public class AdminCmsBannerController {

    @Autowired private CmsBannerService bannerService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String position) {
        AdminApiSupport.require(permissionService, "cms-banners", "list");
        Page<CmsBanner> result = bannerService.searchForAdmin(
                keyword, status, position, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("获取成功", result.map(this::toDto)));
    }

    @GetMapping("/meta")
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "cms-banners", "list");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("positions", List.of(Map.of("value", "home", "label", "首页")));
        meta.put("linkTargets", List.of(
                Map.of("value", "_self", "label", "当前窗口"),
                Map.of("value", "_blank", "label", "新窗口")
        ));
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-banners", "read");
        return bannerService.findActiveById(id)
                .<ResponseEntity<ApiResponse<Map<String, Object>>>>map(e ->
                        ResponseEntity.ok(ApiResponse.success("获取成功", toDto(e))))
                .orElseGet(() -> ResponseEntity.ok(ApiResponse.error("Banner 不存在")));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CmsBannerFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-banners", "create");
        try {
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDto(bannerService.create(request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> update(
            @PathVariable UUID id, @Valid @RequestBody CmsBannerFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-banners", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDto(bannerService.update(id, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-banners", "delete");
        try {
            bannerService.delete(id);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<Void>> enable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-banners", "update");
        try {
            bannerService.enable(id);
            return ResponseEntity.ok(ApiResponse.success("已启用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-banners", "update");
        try {
            bannerService.disable(id);
            return ResponseEntity.ok(ApiResponse.success("已禁用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> toDto(CmsBanner e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("title", e.getTitle());
        m.put("imageUrl", e.getImageUrl());
        m.put("linkUrl", e.getLinkUrl());
        m.put("linkTarget", e.getLinkTarget());
        m.put("position", e.getPosition());
        m.put("sortOrder", e.getSortOrder());
        m.put("status", e.getStatus());
        m.put("updatedAt", e.getUpdatedAt());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }
}
