package com.appsbj.sigan.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 对外展示的系统版本。默认跟随构建时 pom.xml 中的版本。
 */
@Component
public class AppVersion {

    /** 旧初始化脚本写入的占位值，视为未设置。 */
    static final String LEGACY_PLACEHOLDER = "1.0.0";
    static final String UNKNOWN = "dev";

    private final String buildVersion;

    public AppVersion(ObjectProvider<BuildProperties> buildProperties) {
        BuildProperties properties = buildProperties.getIfAvailable();
        String version = properties == null ? null : properties.getVersion();
        this.buildVersion = StringUtils.hasText(version) ? version : UNKNOWN;
    }

    public String buildVersion() {
        return buildVersion;
    }

    /**
     * @param configured 系统配置 system.version 的值，可为空
     * @return 自定义版本；未设置时返回构建版本
     */
    public String display(String configured) {
        if (!StringUtils.hasText(configured) || LEGACY_PLACEHOLDER.equals(configured.trim())) {
            return buildVersion;
        }
        return configured.trim();
    }
}
