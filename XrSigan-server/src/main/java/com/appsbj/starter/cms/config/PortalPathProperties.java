package com.appsbj.starter.cms.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 门户 URL 前缀配置。默认 {@code /} 表示官网在根路径（/about），{@code /portal} 为旧版前缀。
 */
@Component
public class PortalPathProperties {

    @Value("${app.portal.base-path:/}")
    private String basePath;

    @Value("${app.portal.serves-home:true}")
    private boolean servesHome;

    /**
     * 操作日志拦截器排除路径（可选覆盖，未配置则按 base-path 自动生成）。
     */
    @Value("${app.portal.operation-log-exclude-patterns:#{null}}")
    private List<String> operationLogExcludePatterns;

    public boolean servesHome() {
        return servesHome;
    }

    /** 规范化前缀：根路径返回空串，否则返回 /portal 形式（无尾斜杠） */
    public String normalizedBase() {
        if (basePath == null) {
            return "";
        }
        String base = basePath.trim();
        if (base.isEmpty() || "/".equals(base)) {
            return "";
        }
        if (!base.startsWith("/")) {
            base = "/" + base;
        }
        while (base.endsWith("/") && base.length() > 1) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    public boolean atRoot() {
        return normalizedBase().isEmpty();
    }

    /** 拼接门户路径，如 path("/about") → /about 或 /portal/about */
    public String path(String suffix) {
        String p = suffix == null ? "" : suffix.trim();
        if (p.isEmpty() || "/".equals(p)) {
            return normalizedBase().isEmpty() ? "/" : normalizedBase() + "/";
        }
        if (!p.startsWith("/")) {
            p = "/" + p;
        }
        return normalizedBase() + p;
    }

    public String pagePath(String slug) {
        if ("about".equals(slug)) {
            return path("/about");
        }
        if ("contact".equals(slug)) {
            return path("/contact");
        }
        return path("/page/" + slug);
    }

    public String articlePath(String slug) {
        return path("/articles/" + slug);
    }

    /** 官网公开页：操作日志拦截器不记录这些路径 */
    public List<String> resolveOperationLogExcludePatterns() {
        if (operationLogExcludePatterns != null && !operationLogExcludePatterns.isEmpty()) {
            return List.copyOf(operationLogExcludePatterns);
        }
        List<String> patterns = new ArrayList<>();
        if (atRoot()) {
            patterns.add("/");
            patterns.add("/about");
            patterns.add("/contact");
            patterns.add("/faq");
            patterns.add("/links");
            patterns.add("/sitemap");
            patterns.add("/articles");
            patterns.add("/articles/**");
            patterns.add("/page/**");
            patterns.add("/portal/**");
        } else {
            patterns.add(normalizedBase() + "/**");
        }
        patterns.add("/sitemap.xml");
        return Collections.unmodifiableList(patterns);
    }
}
