package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.dto.LoginRateLimitForm;
import com.appsbj.sigan.dto.SingleSessionForm;
import com.appsbj.sigan.dto.admin.AdminSystemConfigDto;
import com.appsbj.sigan.security.security.LoginProtectionConfigKeys;
import com.appsbj.sigan.security.session.SingleSessionConfigKeys;
import com.appsbj.sigan.ai.config.AiProviderConfigKeys;
import com.appsbj.sigan.system.entity.SystemConfig;
import com.appsbj.sigan.system.service.SystemConfigService;
import com.appsbj.sigan.user.service.PermissionService;
import com.appsbj.sigan.util.LoginProtectionConfigUtil;
import com.appsbj.sigan.util.SingleSessionConfigUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/settings")
public class AdminSettingsController {

    private static final Logger logger = LoggerFactory.getLogger(AdminSettingsController.class);
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.shared();

    @Autowired private SystemConfigService systemConfigService;
    @Autowired private PermissionService permissionService;
    @Autowired private LoginProtectionConfigUtil loginProtectionConfigUtil;
    @Autowired private SingleSessionConfigUtil singleSessionConfigUtil;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AdminSystemConfigDto>>> list() {
        AdminApiSupport.require(permissionService, "settings", "list");
        List<AdminSystemConfigDto> list = systemConfigService.findActive().stream()
                .filter(item -> !LoginProtectionConfigKeys.ENABLED.equals(item.getConfigKey())
                        && !LoginProtectionConfigKeys.CONFIG.equals(item.getConfigKey())
                        && !SingleSessionConfigKeys.ENABLED.equals(item.getConfigKey())
                        && !AiProviderConfigKeys.PROVIDER.equals(item.getConfigKey()))
                .map(this::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", list));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminSystemConfigDto>> create(@RequestBody AdminSystemConfigDto form) {
        AdminApiSupport.require(permissionService, "settings", "create");
        try {
            form.setId(null);
            return ResponseEntity.ok(ApiResponse.success("保存成功", toDto(saveConfig(form))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("创建配置失败", e);
            return ResponseEntity.ok(ApiResponse.error("保存失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminSystemConfigDto>> update(
            @PathVariable String id, @RequestBody AdminSystemConfigDto form) {
        AdminApiSupport.require(permissionService, "settings", "update");
        try {
            form.setId(UUID.fromString(id));
            return ResponseEntity.ok(ApiResponse.success("保存成功", toDto(saveConfig(form))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("更新配置失败", e);
            return ResponseEntity.ok(ApiResponse.error("保存失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "settings", "delete");
        try {
            SystemConfig config = systemConfigService.findById(UUID.fromString(id));
            if (config == null) {
                return ResponseEntity.ok(ApiResponse.error("配置不存在"));
            }
            if (isProtectedConfigKey(config.getConfigKey())
                    || AiProviderConfigKeys.PROVIDER.equals(config.getConfigKey())) {
                return ResponseEntity.ok(ApiResponse.error("内置配置不允许删除"));
            }
            systemConfigService.deleteById(UUID.fromString(id));
            return ResponseEntity.ok(ApiResponse.success("删除成功"));
        } catch (Exception e) {
            logger.error("删除配置失败", e);
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    @GetMapping("/login-ratelimit")
    public ResponseEntity<ApiResponse<LoginRateLimitForm>> getLoginRateLimit() {
        AdminApiSupport.require(permissionService, "settings", "list");
        return ResponseEntity.ok(ApiResponse.success("获取成功", loginProtectionConfigUtil.buildForm()));
    }

    @PutMapping("/login-ratelimit")
    public ResponseEntity<ApiResponse<LoginRateLimitForm>> saveLoginRateLimit(
            @RequestBody LoginRateLimitForm form) {
        AdminApiSupport.require(permissionService, "settings", "update");
        try {
            loginProtectionConfigUtil.saveForm(form);
            return ResponseEntity.ok(ApiResponse.success("保存成功", loginProtectionConfigUtil.buildForm()));
        } catch (Exception e) {
            logger.error("保存登录限流失败", e);
            return ResponseEntity.ok(ApiResponse.error("保存失败：" + e.getMessage()));
        }
    }

    @GetMapping("/single-session")
    public ResponseEntity<ApiResponse<SingleSessionForm>> getSingleSession() {
        AdminApiSupport.require(permissionService, "settings", "list");
        return ResponseEntity.ok(ApiResponse.success("获取成功", singleSessionConfigUtil.buildForm()));
    }

    @PutMapping("/single-session")
    public ResponseEntity<ApiResponse<SingleSessionForm>> saveSingleSession(
            @RequestBody SingleSessionForm form) {
        AdminApiSupport.require(permissionService, "settings", "update");
        try {
            singleSessionConfigUtil.saveForm(form);
            return ResponseEntity.ok(ApiResponse.success("保存成功", singleSessionConfigUtil.buildForm()));
        } catch (Exception e) {
            logger.error("保存单设备登录失败", e);
            return ResponseEntity.ok(ApiResponse.error("保存失败：" + e.getMessage()));
        }
    }

    private SystemConfig saveConfig(AdminSystemConfigDto form) {
        if (form.getConfigKey() == null || form.getConfigKey().isBlank()) {
            throw new ValidationException("配置键不能为空");
        }
        if (AiProviderConfigKeys.PROVIDER.equals(form.getConfigKey().trim())) {
            throw new ValidationException("AI 供应商配置请在 AI 设置中修改");
        }
        SystemConfig config;
        if (form.getId() != null) {
            config = systemConfigService.findById(form.getId());
            if (config == null) {
                throw new ValidationException("配置不存在");
            }
            if (AiProviderConfigKeys.PROVIDER.equals(config.getConfigKey())) {
                throw new ValidationException("AI 供应商配置请在 AI 设置中修改");
            }
            if (isProtectedConfigKey(config.getConfigKey())) {
                form.setConfigKey(config.getConfigKey());
            } else if (!config.getConfigKey().equals(form.getConfigKey())
                    && systemConfigService.existsByConfigKey(form.getConfigKey())) {
                throw new ValidationException("配置键已存在");
            }
        } else {
            if (systemConfigService.existsByConfigKey(form.getConfigKey())) {
                throw new ValidationException("配置键已存在");
            }
            config = new SystemConfig();
        }

        config.setConfigKey(form.getConfigKey().trim());
        config.setDescription(form.getDescription());
        SystemConfig.ValueType valueType;
        try {
            valueType = SystemConfig.ValueType.valueOf(
                    form.getValueType() != null ? form.getValueType() : "TEXT");
        } catch (Exception e) {
            throw new ValidationException("无效的值类型");
        }
        config.setValueType(valueType);
        String value = form.getConfigValue() != null ? form.getConfigValue() : "";
        if (valueType == SystemConfig.ValueType.BOOLEAN) {
            String v = value.trim().toLowerCase();
            if (!("true".equals(v) || "false".equals(v) || "1".equals(v) || "0".equals(v))) {
                throw new ValidationException("布尔类型只接受 true/false 或 1/0");
            }
            value = ("1".equals(v) || "true".equals(v)) ? "true" : "false";
        } else if (valueType == SystemConfig.ValueType.NUMBER) {
            try {
                new BigDecimal(value.trim());
            } catch (Exception e) {
                throw new ValidationException("数字类型的值不合法");
            }
        } else if (valueType == SystemConfig.ValueType.JSON) {
            try {
                OBJECT_MAPPER.readTree(value);
            } catch (Exception e) {
                throw new ValidationException("JSON 格式不合法");
            }
        }
        config.setConfigValue(value);
        return systemConfigService.save(config);
    }

    private AdminSystemConfigDto toDto(SystemConfig config) {
        AdminSystemConfigDto dto = new AdminSystemConfigDto();
        dto.setId(config.getId());
        dto.setConfigKey(config.getConfigKey());
        dto.setConfigValue(config.getConfigValue());
        dto.setDescription(config.getDescription());
        dto.setValueType(config.getValueType() != null ? config.getValueType().name() : "TEXT");
        dto.setProtectedKey(isProtectedConfigKey(config.getConfigKey()));
        return dto;
    }

    private static boolean isProtectedConfigKey(String configKey) {
        return configKey != null
                && (configKey.startsWith("system.") || configKey.startsWith("cms.site."));
    }
}
