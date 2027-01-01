package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.dto.admin.AdminTermsRuleDto;
import com.appsbj.sigan.system.dto.TermsRuleFormRequest;
import com.appsbj.sigan.system.entity.TermsRule;
import com.appsbj.sigan.system.service.TermsRuleService;
import com.appsbj.sigan.user.service.PermissionService;
import com.appsbj.sigan.web.HtmlSanitize;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/terms-rules")
public class AdminTermsRuleController {

    private static final Logger logger = LoggerFactory.getLogger(AdminTermsRuleController.class);

    @Autowired private TermsRuleService termsRuleService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Page<AdminTermsRuleDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        AdminApiSupport.require(permissionService, "terms-rules", "list");
        Page<TermsRule> rules = termsRuleService.searchForAdmin(
                keyword, status, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("获取成功", rules.map(this::toDto)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<AdminTermsRuleDto>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "terms-rules", "read");
        TermsRule rule = termsRuleService.findActiveById(id).orElse(null);
        if (rule == null) {
            return ResponseEntity.ok(ApiResponse.error("条款与规则不存在"));
        }
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDto(rule)));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<AdminTermsRuleDto>> create(@RequestBody TermsRuleFormRequest request) {
        AdminApiSupport.require(permissionService, "terms-rules", "create");
        try {
            sanitizeForm(request);
            TermsRule saved = termsRuleService.create(request);
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("创建条款与规则失败", e);
            return ResponseEntity.ok(ApiResponse.error("创建失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<AdminTermsRuleDto>> update(
            @PathVariable UUID id, @RequestBody TermsRuleFormRequest request) {
        AdminApiSupport.require(permissionService, "terms-rules", "update");
        try {
            sanitizeForm(request);
            TermsRule saved = termsRuleService.update(id, request);
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("更新条款与规则失败", e);
            return ResponseEntity.ok(ApiResponse.error("更新失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "terms-rules", "delete");
        try {
            termsRuleService.delete(id);
            return ResponseEntity.ok(ApiResponse.success("删除成功"));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("删除条款与规则失败", e);
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<Void>> enable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "terms-rules", "status");
        try {
            termsRuleService.enable(id);
            return ResponseEntity.ok(ApiResponse.success("已启用"));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("启用条款与规则失败", e);
            return ResponseEntity.ok(ApiResponse.error("启用失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "terms-rules", "status");
        try {
            termsRuleService.disable(id);
            return ResponseEntity.ok(ApiResponse.success("已禁用"));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("禁用条款与规则失败", e);
            return ResponseEntity.ok(ApiResponse.error("禁用失败：" + e.getMessage()));
        }
    }

    private AdminTermsRuleDto toDto(TermsRule rule) {
        AdminTermsRuleDto dto = new AdminTermsRuleDto();
        dto.setId(rule.getId());
        dto.setTitle(rule.getTitle());
        dto.setSlug(rule.getSlug());
        dto.setContent(HtmlSanitize.content(rule.getContent()));
        dto.setSortOrder(rule.getSortOrder());
        dto.setStatus(rule.getStatus());
        dto.setCreatedAt(rule.getCreatedAt());
        dto.setUpdatedAt(rule.getUpdatedAt());
        return dto;
    }

    private static void sanitizeForm(TermsRuleFormRequest request) {
        if (request == null) {
            throw ValidationException.format("内容不能为空");
        }
        String sanitized = HtmlSanitize.content(request.getContent());
        if (sanitized == null || sanitized.isBlank()) {
            throw ValidationException.format("内容不能为空");
        }
        request.setContent(sanitized);
    }
}
