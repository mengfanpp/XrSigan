package com.appsbj.starter.config;

import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.web.menu.MenuPermissionContributor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 流程管理、待办任务菜单权限（仅 {@code app.workflow.enabled=true} 时注册）。
 */
@Component
@Order(50)
@ConditionalOnProperty(prefix = "app.workflow", name = "enabled", havingValue = "true")
public class WorkflowMenuPermissionContributor implements MenuPermissionContributor {

    @Override
    public void contributeDefaults(Map<String, Boolean> target) {
        target.put("processes", true);
        target.put("tasks", true);
    }

    @Override
    public void contribute(String username, PermissionService permissionService, Map<String, Boolean> target) {
        target.put("processes", permissionService.hasPermission(username, "processes", "list"));
        target.put("tasks", permissionService.hasPermission(username, "tasks", "list"));
    }
}
