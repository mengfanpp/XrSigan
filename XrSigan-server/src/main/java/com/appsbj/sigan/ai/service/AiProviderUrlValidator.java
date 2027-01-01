package com.appsbj.sigan.ai.service;

import org.springframework.util.StringUtils;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * AI 供应商 Base URL：只允许 HTTP(S)，并拦截云 metadata / 链路本地地址。
 * 本机和内网地址留给自建模型。
 */
public final class AiProviderUrlValidator {

    private AiProviderUrlValidator() {
    }

    public static String requireSafeBaseUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            throw new IllegalArgumentException("请填写 Base URL");
        }
        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Base URL 格式无效");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("Base URL 仅支持 http/https");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Base URL 不能包含用户信息");
        }
        String host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            throw new IllegalArgumentException("Base URL 缺少主机名");
        }
        String hostLower = host.toLowerCase(Locale.ROOT);
        if ("metadata.google.internal".equals(hostLower) || "169.254.169.254".equals(hostLower)) {
            throw new IllegalArgumentException("不允许访问元数据地址");
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new IllegalArgumentException("无法解析主机：" + host);
            }
            for (InetAddress address : addresses) {
                if (address.isAnyLocalAddress()
                        || address.isLinkLocalAddress()
                        || address.isMulticastAddress()) {
                    throw new IllegalArgumentException("不允许访问该 Base URL 主机：" + host);
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("无法校验 Base URL 主机：" + host);
        }
        return uri.normalize().toString();
    }
}
