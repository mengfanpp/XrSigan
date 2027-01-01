package com.appsbj.sigan.config;

import com.appsbj.sigan.cms.config.CmsModuleProperties;
import com.appsbj.sigan.cms.config.CmsPermissionDefinitions;
import com.appsbj.sigan.config.ai.AiModuleProperties;
import com.appsbj.sigan.config.ai.AiPermissionDefinitions;
import com.appsbj.sigan.security.permission.PermissionConfigProvider;
import com.appsbj.sigan.workflow.config.WorkflowModuleProperties;
import com.appsbj.sigan.workflow.config.WorkflowPermissionDefinitions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 权限配置类
 * 统一管理权限定义和资源显示名称
 * 修改权限或资源显示名称时，只需修改此文件
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@Component
public class PermissionConfig implements PermissionConfigProvider {

    @Autowired
    private WorkflowModuleProperties workflowModuleProperties;

    @Autowired
    private CmsModuleProperties cmsModuleProperties;

    @Autowired
    private AiModuleProperties aiModuleProperties;
    
    /**
     * 管理后台基础路径（可通过配置覆盖）
     */
    private String adminBasePath = "/console";
    
    /**
     * 设置管理后台基础路径
     * 
     * @param path 基础路径，如 "/console"
     */
    public void setAdminBasePath(String path) {
        this.adminBasePath = path;
    }
    
    @Override
    public String getAdminBasePath() {
        return adminBasePath;
    }
    
    /**
     * URL路径到资源名称的映射（特殊映射，不遵循默认规则）
     * Key: URL路径前缀（去掉首斜杠）
     * Value: 资源名称
     * 
     * resource 与 Controller 的 RequestMapping 保持一致（复数形式）
     */
    private static final Map<String, String> URL_RESOURCE_MAP = new HashMap<String, String>() {{
        put("operation-logs", "operation-logs");
    }};
    
    @Override
    public Map<String, String> getUrlResourceMap() {
        return Collections.unmodifiableMap(new HashMap<>(URL_RESOURCE_MAP));
    }
    
    /**
     * 特殊URL路径到权限的映射（不遵循默认推断规则）
     * Key: URL路径模式（支持通配符 * 和 **）
     * Value: 权限数组 {resource, action}
     * 
     * 只有特殊情况才需要在这里定义，大部分URL会自动推断
     */
    private static final Map<String, String[]> BASE_SPECIAL_URL_PERMISSIONS = new LinkedHashMap<String, String[]>() {{
        // 特殊操作需要明确指定（resource 使用复数形式，与 RequestMapping 一致）
        put("/users/*/toggle-status", new String[]{"users", "status"});
        put("/users/meta", new String[]{"users", "list"});
        put("/operation-logs/export", new String[]{"operation-logs", "list"});
        put("/operation-logs/export/*", new String[]{"operation-logs", "list"});
        put("/operation-logs/export/*/download", new String[]{"operation-logs", "list"});
        // GET /profile 会被推断成 profile.list（未定义）→ 403；个人中心只有 read/update/password
        put("/profile", new String[]{"profile", "read"});
        put("/profile/meta", new String[]{"profile", "read"});
        put("/profile/change-password", new String[]{"profile", "password"});
        put("/terms-rules/*/enable", new String[]{"terms-rules", "status"});
        put("/terms-rules/*/disable", new String[]{"terms-rules", "status"});
        // SSR 旧路径
        put("/regions/api/cities", new String[]{"regions", "list"});
        // Admin SPA：/regions/{provinces|cities|districts} 会被推断成 regions.read，但仅定义了 list
        put("/regions/provinces", new String[]{"regions", "list"});
        put("/regions/cities", new String[]{"regions", "list"});
        put("/regions/districts", new String[]{"regions", "list"});
        // Admin SPA：settings 子路径无 settings.read，需显式映射
        put("/settings/login-ratelimit", new String[]{"settings", "list"});
        put("/settings/single-session", new String[]{"settings", "list"});
        put("/uploads/upload", new String[]{"uploads", "create"});
    }};
    
    @Override
    public Map<String, String[]> getSpecialUrlPermissions() {
        Map<String, String[]> merged = new LinkedHashMap<>(BASE_SPECIAL_URL_PERMISSIONS);
        if (cmsModuleProperties.isEnabled()) {
            merged.putAll(CmsPermissionDefinitions.SPECIAL_URL_PERMISSIONS);
        }
        if (workflowModuleProperties.isEnabled()) {
            merged.putAll(WorkflowPermissionDefinitions.SPECIAL_URL_PERMISSIONS);
        }
        if (aiModuleProperties.isEnabled()) {
            merged.putAll(AiPermissionDefinitions.SPECIAL_URL_PERMISSIONS);
        }
        return Collections.unmodifiableMap(merged);
    }

    /**
     * 资源显示名称映射
     * 键：资源代码（resource code，与 RequestMapping 一致，使用复数形式）
     * 值：中文显示名称
     * 
     * 注意：同时包含单数和复数形式，因为操作日志中可能使用单数形式
     */
    private static final Map<String, String> BASE_RESOURCE_DISPLAY_NAMES = new LinkedHashMap<String, String>() {{
        // 复数形式（与 RequestMapping 一致）
        put("users", "用户");
        put("roles", "角色");
        put("permissions", "权限");
        put("organizations", "组织机构");
        put("operation-logs", "操作日志");
        put("settings", "系统设置");
        put("profile", "个人资料");
        put("dashboard", "仪表盘");
        put("reports", "数据报表");
        put("tags", "分类");
        put("terms-rules", "条款与规则");
        put("regions", "行政区划");
        put("uploads", "上传管理");
    }};

    @Override
    public Map<String, String> getResourceDisplayNames() {
        Map<String, String> merged = new LinkedHashMap<>(BASE_RESOURCE_DISPLAY_NAMES);
        if (cmsModuleProperties.isEnabled()) {
            merged.putAll(CmsPermissionDefinitions.RESOURCE_DISPLAY_NAMES);
        }
        if (workflowModuleProperties.isEnabled()) {
            merged.putAll(WorkflowPermissionDefinitions.RESOURCE_DISPLAY_NAMES);
        }
        if (aiModuleProperties.isEnabled()) {
            merged.putAll(AiPermissionDefinitions.RESOURCE_DISPLAY_NAMES);
        }
        return Collections.unmodifiableMap(merged);
    }

    /**
     * 获取指定资源的中文显示名称
     * 如果资源不存在，返回资源代码本身
     * 
     * @param resource 资源代码
     * @return 中文显示名称或资源代码
     */
    public String getResourceDisplayName(String resource) {
        return getResourceDisplayNames().getOrDefault(resource, resource);
    }

    /**
     * 权限定义列表
     * 格式: {name, description, resource, action}
     */
    private static final List<String[]> BASE_PERMISSION_DEFINITIONS = Arrays.asList(
        // 用户管理模块 - resource 与 @RequestMapping("/users") 一致
        new String[]{"users.list", "查看用户列表", "users", "list"},
        new String[]{"users.create", "创建用户", "users", "create"},
        new String[]{"users.read", "查看用户详情", "users", "read"},
        new String[]{"users.update", "更新用户信息", "users", "update"},
        new String[]{"users.delete", "删除用户", "users", "delete"},
        new String[]{"users.status", "启用/禁用用户", "users", "status"},
        
        // 角色管理模块 - resource 与 @RequestMapping("/roles") 一致
        new String[]{"roles.list", "查看角色列表", "roles", "list"},
        new String[]{"roles.create", "创建角色", "roles", "create"},
        new String[]{"roles.read", "查看角色详情", "roles", "read"},
        new String[]{"roles.update", "更新角色信息", "roles", "update"},
        new String[]{"roles.delete", "删除角色", "roles", "delete"},
        
        // 权限管理模块 - resource 与 @RequestMapping("/permissions") 一致（如果存在）
        new String[]{"permissions.list", "查看权限列表", "permissions", "list"},
        new String[]{"permissions.read", "查看权限详情", "permissions", "read"},
        
        // 标签模块 - resource 与 @RequestMapping("/tags") 一致
        new String[]{"tags.list", "查看标签列表", "tags", "list"},
        new String[]{"tags.create", "创建标签", "tags", "create"},
        new String[]{"tags.read", "查看标签详情", "tags", "read"},
        new String[]{"tags.update", "更新标签信息", "tags", "update"},
        new String[]{"tags.delete", "删除标签", "tags", "delete"},

        new String[]{"terms-rules.list", "查看条款与规则列表", "terms-rules", "list"},
        new String[]{"terms-rules.create", "新建条款与规则", "terms-rules", "create"},
        new String[]{"terms-rules.read", "查看条款与规则", "terms-rules", "read"},
        new String[]{"terms-rules.update", "编辑条款与规则", "terms-rules", "update"},
        new String[]{"terms-rules.delete", "删除条款与规则", "terms-rules", "delete"},
        new String[]{"terms-rules.status", "启用/禁用条款与规则", "terms-rules", "status"},

        new String[]{"regions.list", "查看行政区划", "regions", "list"},
        
        // 组织机构管理模块 - resource 与 @RequestMapping("/organizations") 一致
        new String[]{"organizations.list", "查看组织机构列表", "organizations", "list"},
        new String[]{"organizations.create", "创建组织机构", "organizations", "create"},
        new String[]{"organizations.read", "查看组织机构详情", "organizations", "read"},
        new String[]{"organizations.update", "更新组织机构信息", "organizations", "update"},
        new String[]{"organizations.delete", "删除组织机构", "organizations", "delete"},
        
        // 系统设置模块 - resource 与 @RequestMapping("/settings") 一致
        new String[]{"settings.list", "查看系统设置", "settings", "list"},
        new String[]{"settings.create", "创建系统配置", "settings", "create"},
        new String[]{"settings.update", "更新系统配置", "settings", "update"},
        new String[]{"settings.delete", "删除系统配置", "settings", "delete"},

        new String[]{"uploads.list", "查看上传文件列表", "uploads", "list"},
        new String[]{"uploads.read", "查看上传文件详情", "uploads", "read"},
        new String[]{"uploads.create", "上传文件", "uploads", "create"},
        new String[]{"uploads.delete", "删除上传文件", "uploads", "delete"},
        
        // 报表统计模块 - resource 与 @RequestMapping("/reports") 一致
        new String[]{"reports.list", "查看数据报表", "reports", "list"},
        
        // 个人资料模块
        new String[]{"profile.read", "查看个人资料", "profile", "read"},
        new String[]{"profile.update", "更新个人资料", "profile", "update"},
        new String[]{"profile.password", "修改密码", "profile", "password"},
        
        // 仪表盘模块
        new String[]{"dashboard.read", "查看仪表盘", "dashboard", "read"},
        
        // 操作日志模块 - resource 与 @RequestMapping("/operation-logs") 一致
        new String[]{"operation-logs.list", "查看操作日志列表", "operation-logs", "list"},
        new String[]{"operation-logs.read", "查看操作日志详情", "operation-logs", "read"}
    );

    @Override
    public List<String[]> getPermissionDefinitions() {
        List<String[]> merged = new ArrayList<>(BASE_PERMISSION_DEFINITIONS);
        if (cmsModuleProperties.isEnabled()) {
            merged.addAll(CmsPermissionDefinitions.PERMISSION_DEFINITIONS);
        }
        if (workflowModuleProperties.isEnabled()) {
            merged.addAll(WorkflowPermissionDefinitions.PERMISSION_DEFINITIONS);
        }
        if (aiModuleProperties.isEnabled()) {
            merged.addAll(AiPermissionDefinitions.PERMISSION_DEFINITIONS);
        }
        return Collections.unmodifiableList(merged);
    }

    /**
     * 获取所有资源代码（去重）
     * 
     * @return 资源代码集合
     */
    public Set<String> getAllResources() {
        Set<String> resources = new LinkedHashSet<>();
        for (String[] def : getPermissionDefinitions()) {
            if (def.length >= 3) {
                resources.add(def[2]); // resource 在索引 2
            }
        }
        return Collections.unmodifiableSet(resources);
    }

    /** 按资源前缀筛选（如 cms- 用于菜单权限自动发现） */
    public Set<String> getResourcesByPrefix(String prefix) {
        Set<String> matched = new LinkedHashSet<>();
        for (String resource : getAllResources()) {
            if (resource.startsWith(prefix)) {
                matched.add(resource);
            }
        }
        return Collections.unmodifiableSet(matched);
    }

    /**
     * 检查URL是否需要权限验证
     * 
     * @param urlPath URL路径
     * @return 是否需要权限验证
     */
    @Override
    public boolean requiresPermission(String urlPath) {
        if (urlPath == null) {
            return false;
        }

        // Admin JSON API：除 bootstrap 外一律需要权限（推断失败则 403）
        if (urlPath.startsWith("/api/v1/admin")) {
            if (urlPath.equals("/api/v1/admin/bootstrap")
                    || urlPath.startsWith("/api/v1/admin/bootstrap/")) {
                return false;
            }
            // 组织/用户下拉：过滤器放行，由 Controller requireAny 校验
            if (urlPath.equals("/api/v1/admin/organizations/options")
                    || urlPath.equals("/api/v1/admin/users/options")) {
                return false;
            }
            // CMS 图片上传可被多个编辑权限复用，过滤器放行后由控制器校验
            if (urlPath.equals("/api/v1/admin/cms/upload/image")) {
                return false;
            }
            // 对话页也要读知识库状态，过滤器放行后由控制器校验 chat 或 knowledge
            if (urlPath.equals("/api/v1/admin/ai/knowledge/status")) {
                return false;
            }
            return true;
        }

        // 管理后台根路径（仪表盘）需要 dashboard.read —— 须在 normalize 前判断，否则与门户 "/" 混淆
        if (urlPath.equals(adminBasePath) || urlPath.equals(adminBasePath + "/")) {
            return true;
        }

        // 官网门户公开页（仅 CMS 启用时）
        if (cmsModuleProperties.isEnabled() && isPortalPublicPath(urlPath)) {
            return false;
        }

        if (urlPath.equals("/")
                || urlPath.equals("/login")
                || urlPath.equals("/sitemap.xml")
                || urlPath.startsWith("/test")
                || urlPath.startsWith("/css")
                || urlPath.startsWith("/js")
                || urlPath.startsWith("/images")
                || urlPath.startsWith("/files")
                || urlPath.equals("/favicon.ico")
                || urlPath.startsWith("/.well-known")
                || urlPath.startsWith("/error")) {
            return false;
        }

        String normalized = normalizeAdminPath(urlPath);

        if (normalized.equals("/login")
                || normalized.equals("/no-access")
                || normalized.equals("/captcha")
                || normalized.startsWith("/forgot-password")
                || normalized.startsWith("/error")) {
            return false;
        }

        // 去掉 admin 前缀后的根路径（理论上已由上方 adminBasePath 分支覆盖）
        if (normalized.equals("/")) {
            return true;
        }

        String[] pathSegments = normalized.split("/");
        if (pathSegments.length >= 2) {
            String resourceSegment = pathSegments[1];
            if (getResourceDisplayNames().containsKey(resourceSegment)
                    || URL_RESOURCE_MAP.containsKey(resourceSegment)) {
                return true;
            }
        }

        return false;
    }

    private String normalizeAdminPath(String urlPath) {
        if (urlPath == null) {
            return null;
        }
        String normalized = urlPath;
        if (normalized.startsWith(adminBasePath)) {
            normalized = normalized.substring(adminBasePath.length());
            if (normalized.isEmpty()) {
                normalized = "/";
            }
        }
        return normalized;
    }

    private static boolean isPortalPublicPath(String urlPath) {
        if (urlPath == null || urlPath.isEmpty()) {
            return false;
        }
        if (urlPath.equals("/")
                || urlPath.equals("/about")
                || urlPath.equals("/contact")
                || urlPath.equals("/faq")
                || urlPath.equals("/links")
                || urlPath.equals("/sitemap")
                || urlPath.equals("/articles")
                || urlPath.startsWith("/articles/")) {
            return true;
        }
        return urlPath.startsWith("/page/") || urlPath.startsWith("/portal");
    }
}
