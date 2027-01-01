package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.base.exception.ValidationException;

import java.net.URI;
import java.util.Locale;

/**
 * CMS 菜单、Banner、友情链接只允许站内路径和安全协议，避免 javascript: 一类地址进入门户。
 */
public final class CmsSafeUrl {

    private CmsSafeUrl() {
    }

    public static String requireSafe(String raw, boolean allowBlank) {
        String url = raw == null ? "" : raw.trim();
        if (url.isEmpty()) {
            if (allowBlank) {
                return "";
            }
            throw ValidationException.format("链接地址不能为空");
        }
        if (!isSafe(url)) {
            throw ValidationException.format("链接只允许站内路径，或 http、https、mailto 地址");
        }
        return url;
    }

    public static String safeOrEmpty(String raw) {
        String url = raw == null ? "" : raw.trim();
        return isSafe(url) ? url : "";
    }

    public static boolean isSafe(String raw) {
        if (raw == null) {
            return false;
        }
        String url = raw.trim();
        if (url.isEmpty()) {
            return false;
        }
        if (url.startsWith("/") && !url.startsWith("//")) {
            return !containsWhitespaceOrControl(url);
        }
        int colon = url.indexOf(':');
        if (colon <= 0) {
            return false;
        }
        String scheme = url.substring(0, colon).toLowerCase(Locale.ROOT);
        if (!("http".equals(scheme) || "https".equals(scheme) || "mailto".equals(scheme))) {
            return false;
        }
        try {
            URI uri = URI.create(url);
            if ("mailto".equals(scheme)) {
                return uri.getSchemeSpecificPart() != null && !uri.getSchemeSpecificPart().isBlank();
            }
            return uri.getHost() != null && !uri.getHost().isBlank();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean containsWhitespaceOrControl(String url) {
        for (int i = 0; i < url.length(); i++) {
            char c = url.charAt(i);
            if (c <= 0x20 || c == 0x7f) {
                return true;
            }
        }
        return false;
    }
}
