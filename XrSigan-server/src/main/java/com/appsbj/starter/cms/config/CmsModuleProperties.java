package com.appsbj.starter.cms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * CMS / 官网门户模块开关（默认关闭）。
 * <p>
 * 启用方式：{@code app.cms.enabled=true}，并执行 init_cms.sql（见 docs/db/CMS_MODULE.md）。
 */
@ConfigurationProperties(prefix = "app.cms")
public class CmsModuleProperties {

    /**
     * 是否启用 CMS（站点/菜单/文章/Banner 管理 + 官网门户）。
     * 默认 {@code false}，纯管理后台可保持关闭。
     */
    private boolean enabled = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
