package com.appsbj.starter.storage.config;

import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.web.menu.MenuPermissionContributor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 上传管理菜单权限（与 starter-lib {@code CoreMenuPermissionContributor} 互补，便于未升级 starter-web 时生效）。
 */
@Component
@Order(100)
public class UploadMenuPermissionContributor implements MenuPermissionContributor {

    @Override
    public void contributeDefaults(Map<String, Boolean> target) {
        target.put("uploads", true);
    }

    @Override
    public void contribute(String username, PermissionService permissionService, Map<String, Boolean> target) {
        if (!target.containsKey("uploads")) {
            target.put("uploads", permissionService.hasPermission(username, "uploads", "list"));
        }
    }
}
