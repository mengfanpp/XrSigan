package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsFaqFormRequest;
import com.appsbj.starter.cms.entity.CmsFaq;
import com.appsbj.starter.cms.service.CmsFaqService;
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
@RequestMapping("/api/v1/admin/cms/faqs")
public class AdminCmsFaqController {

    @Autowired private CmsFaqService faqService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        AdminApiSupport.require(permissionService, "cms-faqs", "list");
        Page<CmsFaq> result = faqService.searchForAdmin(keyword, status, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("获取成功", result.map(this::toDto)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-faqs", "read");
        return faqService.findActiveById(id)
                .<ResponseEntity<ApiResponse<Map<String, Object>>>>map(e ->
                        ResponseEntity.ok(ApiResponse.success("获取成功", toDto(e))))
                .orElseGet(() -> ResponseEntity.ok(ApiResponse.error("FAQ 不存在")));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody CmsFaqFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-faqs", "create");
        try {
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDto(faqService.create(request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> update(
            @PathVariable UUID id, @Valid @RequestBody CmsFaqFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-faqs", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDto(faqService.update(id, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-faqs", "delete");
        try {
            faqService.delete(id);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<Void>> enable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-faqs", "update");
        try {
            faqService.enable(id);
            return ResponseEntity.ok(ApiResponse.success("已启用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "cms-faqs", "update");
        try {
            faqService.disable(id);
            return ResponseEntity.ok(ApiResponse.success("已禁用", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> toDto(CmsFaq e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("question", e.getQuestion());
        m.put("answer", e.getAnswer());
        m.put("category", e.getCategory());
        m.put("sortOrder", e.getSortOrder());
        m.put("status", e.getStatus());
        m.put("updatedAt", e.getUpdatedAt());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }
}
