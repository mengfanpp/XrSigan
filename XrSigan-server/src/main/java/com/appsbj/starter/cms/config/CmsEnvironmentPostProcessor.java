package com.appsbj.starter.cms.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.HashMap;
import java.util.Map;

/**
 * CMS 关闭时强制 {@code app.portal.serves-home=false}，保证 {@code /} 走管理端根重定向。
 */
public class CmsEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY_SOURCE_NAME = "cmsModulePortalDefaults";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        boolean enabled = Boolean.parseBoolean(
                environment.getProperty("app.cms.enabled", "false"));
        if (enabled) {
            return;
        }

        Map<String, Object> properties = new HashMap<>();
        properties.put("app.portal.serves-home", "false");
        environment.getPropertySources().addFirst(
                new MapPropertySource(PROPERTY_SOURCE_NAME, properties));
    }
}
