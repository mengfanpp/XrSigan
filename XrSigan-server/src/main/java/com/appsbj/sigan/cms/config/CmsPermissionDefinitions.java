package com.appsbj.sigan.cms.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CMS 模块相关权限定义（仅在 {@link CmsModuleProperties#isEnabled()} 为 true 时注册）。
 */
public final class CmsPermissionDefinitions {

    private CmsPermissionDefinitions() {
    }

    public static final Map<String, String> RESOURCE_DISPLAY_NAMES;

    public static final Map<String, String[]> SPECIAL_URL_PERMISSIONS;

    public static final List<String[]> PERMISSION_DEFINITIONS;

    static {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("cms-site-settings", "CMS站点设置");
        names.put("cms-menus", "CMS菜单");
        names.put("cms-pages", "CMS单页");
        names.put("cms-faqs", "CMS常见问题");
        names.put("cms-links", "CMS友情链接");
        names.put("cms-articles", "CMS文章");
        names.put("cms-banners", "CMS Banner");
        names.put("cms-upload", "CMS图片上传");
        RESOURCE_DISPLAY_NAMES = Collections.unmodifiableMap(names);

        Map<String, String[]> special = new LinkedHashMap<>();
        special.put("/cms-menus/*/items/reorder", new String[]{"cms-menus", "update"});
        special.put("/cms-pages/*/enable", new String[]{"cms-pages", "update"});
        special.put("/cms-pages/*/disable", new String[]{"cms-pages", "update"});
        special.put("/cms-faqs/*/enable", new String[]{"cms-faqs", "update"});
        special.put("/cms-faqs/*/disable", new String[]{"cms-faqs", "update"});
        special.put("/cms-links/*/enable", new String[]{"cms-links", "update"});
        special.put("/cms-links/*/disable", new String[]{"cms-links", "update"});
        special.put("/cms-articles/*/enable", new String[]{"cms-articles", "update"});
        special.put("/cms-articles/*/disable", new String[]{"cms-articles", "update"});
        special.put("/cms-banners/*/enable", new String[]{"cms-banners", "update"});
        special.put("/cms-banners/*/disable", new String[]{"cms-banners", "update"});
        SPECIAL_URL_PERMISSIONS = Collections.unmodifiableMap(special);

        PERMISSION_DEFINITIONS = Collections.unmodifiableList(Arrays.asList(
                new String[]{"cms-site-settings.read", "查看CMS站点设置", "cms-site-settings", "read"},
                new String[]{"cms-site-settings.list", "查看CMS站点设置", "cms-site-settings", "list"},
                new String[]{"cms-site-settings.update", "更新CMS站点设置", "cms-site-settings", "update"},
                new String[]{"cms-site-settings.create", "保存CMS站点设置", "cms-site-settings", "create"},
                new String[]{"cms-menus.list", "查看CMS菜单", "cms-menus", "list"},
                new String[]{"cms-menus.create", "创建CMS菜单项", "cms-menus", "create"},
                new String[]{"cms-menus.read", "查看CMS菜单项", "cms-menus", "read"},
                new String[]{"cms-menus.update", "更新CMS菜单项", "cms-menus", "update"},
                new String[]{"cms-menus.delete", "删除CMS菜单项", "cms-menus", "delete"},
                new String[]{"cms-pages.list", "查看CMS单页列表", "cms-pages", "list"},
                new String[]{"cms-pages.create", "创建CMS单页", "cms-pages", "create"},
                new String[]{"cms-pages.read", "查看CMS单页", "cms-pages", "read"},
                new String[]{"cms-pages.update", "更新CMS单页", "cms-pages", "update"},
                new String[]{"cms-pages.delete", "删除CMS单页", "cms-pages", "delete"},
                new String[]{"cms-pages.status", "启用/禁用CMS单页", "cms-pages", "status"},
                new String[]{"cms-faqs.list", "查看CMS FAQ列表", "cms-faqs", "list"},
                new String[]{"cms-faqs.create", "创建CMS FAQ", "cms-faqs", "create"},
                new String[]{"cms-faqs.read", "查看CMS FAQ", "cms-faqs", "read"},
                new String[]{"cms-faqs.update", "更新CMS FAQ", "cms-faqs", "update"},
                new String[]{"cms-faqs.delete", "删除CMS FAQ", "cms-faqs", "delete"},
                new String[]{"cms-faqs.status", "启用/禁用CMS FAQ", "cms-faqs", "status"},
                new String[]{"cms-links.list", "查看CMS友情链接", "cms-links", "list"},
                new String[]{"cms-links.create", "创建CMS友情链接", "cms-links", "create"},
                new String[]{"cms-links.read", "查看CMS友情链接", "cms-links", "read"},
                new String[]{"cms-links.update", "更新CMS友情链接", "cms-links", "update"},
                new String[]{"cms-links.delete", "删除CMS友情链接", "cms-links", "delete"},
                new String[]{"cms-links.status", "启用/禁用CMS友情链接", "cms-links", "status"},
                new String[]{"cms-articles.list", "查看CMS文章列表", "cms-articles", "list"},
                new String[]{"cms-articles.create", "创建CMS文章", "cms-articles", "create"},
                new String[]{"cms-articles.read", "查看CMS文章", "cms-articles", "read"},
                new String[]{"cms-articles.update", "更新CMS文章", "cms-articles", "update"},
                new String[]{"cms-articles.delete", "删除CMS文章", "cms-articles", "delete"},
                new String[]{"cms-articles.status", "启用/禁用CMS文章", "cms-articles", "status"},
                new String[]{"cms-banners.list", "查看CMS Banner列表", "cms-banners", "list"},
                new String[]{"cms-banners.create", "创建CMS Banner", "cms-banners", "create"},
                new String[]{"cms-banners.read", "查看CMS Banner", "cms-banners", "read"},
                new String[]{"cms-banners.update", "更新CMS Banner", "cms-banners", "update"},
                new String[]{"cms-banners.delete", "删除CMS Banner", "cms-banners", "delete"},
                new String[]{"cms-banners.status", "启用/禁用CMS Banner", "cms-banners", "status"},
                new String[]{"cms-upload.create", "上传CMS图片", "cms-upload", "create"}
        ));
    }
}
