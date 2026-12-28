package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.user.service.PermissionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

/**
 * Admin API 权限辅助：当前 /api 路径尚未走与页面路径相同的 PermissionFilter 推断，
 * 因此在控制器内显式校验 resource/action。
 */
public final class AdminApiSupport {

    private AdminApiSupport() {
    }

    public static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
        return authentication.getName();
    }

    public static void require(PermissionService permissionService, String resource, String action) {
        String username = currentUsername();
        if (permissionService == null || !permissionService.hasPermission(username, resource, action)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限：" + resource + "." + action);
        }
    }

    /**
     * 具备任一 resource.action 即通过（用于组织/用户下拉等跨模块只读选项）。
     * pairs 形如 {{"users","list"},{"organizations","update"}}。
     */
    public static void requireAny(PermissionService permissionService, String[]... pairs) {
        String username = currentUsername();
        if (permissionService == null || pairs == null || pairs.length == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限");
        }
        for (String[] pair : pairs) {
            if (pair != null && pair.length >= 2
                    && permissionService.hasPermission(username, pair[0], pair[1])) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问该资源");
    }

    public static <T> ApiResponse<T> forbidden(String message) {
        return ApiResponse.error(message, "FORBIDDEN");
    }
}
