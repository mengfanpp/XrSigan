package com.appsbj.starter.config.ai;

import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.web.menu.MenuPermissionContributor;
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
    }

    @Override
    public void contribute(String username, PermissionService permissionService, Map<String, Boolean> target) {
        target.put("ai", permissionService.hasPermission(username, "ai", "chat"));
    }
}
