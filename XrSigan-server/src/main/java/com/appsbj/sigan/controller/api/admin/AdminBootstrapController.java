package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.cms.config.CmsModuleProperties;
import com.appsbj.sigan.config.AppVersion;
import com.appsbj.sigan.config.PermissionConfig;
import com.appsbj.sigan.config.ai.AiModuleProperties;
import com.appsbj.sigan.dto.UserInfoDto;
import com.appsbj.sigan.dto.admin.AdminBootstrapDto;
import com.appsbj.sigan.dto.admin.AdminBrandingDto;
import com.appsbj.sigan.security.captcha.CaptchaService;
import com.appsbj.sigan.system.config.SystemConfigKeys;
import com.appsbj.sigan.system.service.SystemConfigService;
import com.appsbj.sigan.user.entity.Permission;
import com.appsbj.sigan.user.entity.Role;
import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.repository.UserRepository;
import com.appsbj.sigan.user.api.PasswordExpirationChecker;
import com.appsbj.sigan.user.service.PermissionService;
import com.appsbj.sigan.user.service.UserService;
import com.appsbj.sigan.web.menu.MenuPermissionContributor;
import com.appsbj.sigan.workflow.config.WorkflowModuleProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 管理端启动与公开品牌信息
 */
@RestController
@RequestMapping("/api/v1")
public class AdminBootstrapController {

    @Autowired(required = false)
    private SystemConfigService systemConfigService;

    @Autowired(required = false)
    private PermissionService permissionService;

    @Autowired(required = false)
    private List<MenuPermissionContributor> menuPermissionContributors = List.of();

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PermissionConfig permissionConfig;

    @Autowired
    private CmsModuleProperties cmsModuleProperties;

    @Autowired
    private WorkflowModuleProperties workflowModuleProperties;

    @Autowired
    private AiModuleProperties aiModuleProperties;

    @Autowired(required = false)
    private CaptchaService captchaService;

    @Autowired
    private AppVersion appVersion;

    @Autowired(required = false)
    private PasswordExpirationChecker passwordExpirationChecker;

    @GetMapping("/public/branding")
    public ResponseEntity<ApiResponse<AdminBrandingDto>> branding() {
        return ResponseEntity.ok(ApiResponse.success("获取成功", buildBranding()));
    }

    @GetMapping("/admin/bootstrap")
    public ResponseEntity<ApiResponse<AdminBootstrapDto>> bootstrap() {
        String username = AdminApiSupport.currentUsername();
        User user = userService.findByUsername(username);
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.error("用户不存在"));
        }
        userService.fillOrganizationNames(List.of(user));

        AdminBootstrapDto dto = new AdminBootstrapDto();
        dto.setBranding(buildBranding());
        dto.setCmsEnabled(cmsModuleProperties.isEnabled());
        dto.setWorkflowEnabled(workflowModuleProperties.isEnabled());
        dto.setAiEnabled(aiModuleProperties.isEnabled());
        dto.setMenuPermissions(buildMenuPermissions(username));
        dto.setPermissions(buildActionPermissions(username));
        UserInfoDto userInfo = UserInfoDto.from(user);
        userInfo.setId(null);
        dto.setUser(userInfo);
        dto.setPasswordExpired(passwordExpirationChecker != null
                && passwordExpirationChecker.isPasswordExpired(username));
        return ResponseEntity.ok(ApiResponse.success("获取成功", dto));
    }

    private AdminBrandingDto buildBranding() {
        String systemName = SystemConfigKeys.DEFAULT_SYSTEM_NAME;
        String configuredVersion = null;
        if (systemConfigService != null) {
            systemName = systemConfigService.getConfigValue(SystemConfigKeys.SYSTEM_NAME, systemName);
            configuredVersion = systemConfigService.getConfigValue(SystemConfigKeys.SYSTEM_VERSION, null);
        }
        String systemVersion = appVersion.display(configuredVersion);
        boolean captchaEnabled = captchaService != null && captchaService.isCaptchaEnabled();
        AdminBrandingDto branding = new AdminBrandingDto(systemName, systemVersion, captchaEnabled);
        branding.setCmsEnabled(cmsModuleProperties.isEnabled());
        return branding;
    }

    private Map<String, Boolean> buildMenuPermissions(String username) {
        Map<String, Boolean> permissions = new HashMap<>();
        if (permissionService == null) {
            for (MenuPermissionContributor contributor : menuPermissionContributors) {
                contributor.contributeDefaults(permissions);
            }
            return permissions;
        }
        for (MenuPermissionContributor contributor : menuPermissionContributors) {
            contributor.contribute(username, permissionService, permissions);
        }
        return permissions;
    }

    /**
     * 当前用户已授权的动作权限码（resource.action），供前端按按钮级显隐。
     * 一次加载角色权限，避免对 hasPermission 逐条查库。
     */
    private Set<String> buildActionPermissions(String username) {
        Set<String> granted = new HashSet<>();
        User user = userRepository.findByUsernameWithRolesAndPermissions(username).orElse(null);
        if (user == null) {
            return granted;
        }
        if (user.isSuperAdmin()) {
            for (String[] def : permissionConfig.getPermissionDefinitions()) {
                if (def.length >= 1 && def[0] != null && !def[0].isBlank()) {
                    granted.add(def[0]);
                }
            }
            return granted;
        }
        if (user.getRoles() == null) {
            return granted;
        }
        for (Role role : user.getRoles()) {
            if (role.getPermissions() == null) {
                continue;
            }
            for (Permission permission : role.getPermissions()) {
                if (permission.getName() != null && !permission.getName().isBlank()) {
                    granted.add(permission.getName());
                } else if (permission.getResource() != null && permission.getAction() != null) {
                    granted.add(permission.getResource() + "." + permission.getAction());
                }
            }
        }
        return granted;
    }
}
