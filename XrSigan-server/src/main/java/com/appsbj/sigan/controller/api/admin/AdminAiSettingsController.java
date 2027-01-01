package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.ai.service.AiProviderSettingsService;
import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.dto.admin.AdminAiSettingsForm;
import com.appsbj.sigan.user.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 助手供应商配置（菜单在 AI 下，不进系统设置）。
 */
@RestController
@RequestMapping("/api/v1/admin/ai/settings")
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AdminAiSettingsController {

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private AiProviderSettingsService settingsService;

    @GetMapping
    public ResponseEntity<ApiResponse<AdminAiSettingsForm>> get() {
        AdminApiSupport.require(permissionService, "ai", "settings");
        return ResponseEntity.ok(ApiResponse.success("ok", settingsService.buildForm()));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<AdminAiSettingsForm>> save(@RequestBody AdminAiSettingsForm form) {
        AdminApiSupport.require(permissionService, "ai", "settings");
        try {
            AdminAiSettingsForm saved = settingsService.saveForm(form);
            String msg = Boolean.TRUE.equals(saved.getNeedsReindex())
                    ? "已保存并生效。知识库建议重建索引，重建期间短暂不可用"
                    : "已保存并生效";
            return ResponseEntity.ok(ApiResponse.success(msg, saved));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("保存失败：" + e.getMessage()));
        }
    }

    @PostMapping("/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> test(@RequestBody(required = false) AdminAiSettingsForm form) {
        AdminApiSupport.require(permissionService, "ai", "settings");
        try {
            Map<String, Object> data = settingsService.testConnection(form);
            return ResponseEntity.ok(ApiResponse.success("连接成功", data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(ApiResponse.error("连接失败：" + detail));
        }
    }
}
