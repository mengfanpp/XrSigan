package com.appsbj.sigan.config.ai;

import com.appsbj.sigan.user.service.PermissionService;
import com.appsbj.sigan.web.menu.MenuPermissionContributor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * AI 助手菜单权限（仅 {@code app.ai.enabled=true} 时注册）。
 */
@Component
@Order(60)
@ConditionalOnProperty(prefix = "app.ai", name = "enabled", havingValue = "true")
public class AiMenuPermissionContributor implements MenuPermissionContributor {

    @Override
    public void contributeDefaults(Map<String, Boolean> target) {
        target.put("ai", true);
        target.put("ai-settings", true);
        target.put("ai-knowledge", true);
    }

    @Override
    public void contribute(String username, PermissionService permissionService, Map<String, Boolean> target) {
        boolean chat = permissionService.hasPermission(username, "ai", "chat");
        boolean settings = permissionService.hasPermission(username, "ai", "settings");
        boolean knowledge = permissionService.hasPermission(username, "ai", "knowledge");
        target.put("ai", chat);
        target.put("ai-settings", settings);
        target.put("ai-knowledge", knowledge);
    }
}
