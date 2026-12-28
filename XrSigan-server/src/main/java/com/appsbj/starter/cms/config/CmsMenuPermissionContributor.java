package com.appsbj.starter.cms.config;

import com.appsbj.starter.config.PermissionConfig;
import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.web.menu.MenuPermissionContributor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

/**
 * CMS 模块菜单权限：从 {@link PermissionConfig} 自动发现 {@code cms-*} 资源，
 * 新增 CMS 菜单只需改 web-starter 的 PermissionConfig，无需升级 starter-lib。
 */
@ConditionalOnCmsEnabled
@Component
@Order(100)
public class CmsMenuPermissionContributor implements MenuPermissionContributor {

    private static final String CMS_RESOURCE_PREFIX = "cms-";

    @Autowired
    private PermissionConfig permissionConfig;

    @Override
    public void contributeDefaults(Map<String, Boolean> target) {
        cmsResources().forEach(resource -> target.put(resource, true));
    }

    @Override
    public void contribute(String username, PermissionService permissionService, Map<String, Boolean> target) {
        for (String resource : cmsResources()) {
            boolean allowed = permissionService.hasPermission(username, resource, "list");
            if ("cms-site-settings".equals(resource)) {
                allowed = allowed || permissionService.hasPermission(username, resource, "read");
            }
            target.put(resource, allowed);
        }
    }

    private Set<String> cmsResources() {
        return permissionConfig.getResourcesByPrefix(CMS_RESOURCE_PREFIX);
    }
}
