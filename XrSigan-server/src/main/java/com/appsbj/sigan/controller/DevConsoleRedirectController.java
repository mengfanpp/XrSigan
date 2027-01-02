package com.appsbj.sigan.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 本地开发时社区后端不托管管理端。官网「管理入口」仍指向 {@code /console/**}，
 * 这里转到 {@code app.admin.console-public-url}；前端没起来时给出提示。
 */
@Controller
@ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText('${app.admin.console-public-url:}')")
public class DevConsoleRedirectController {

    private static final int PROBE_TIMEOUT_MS = 800;

    private final String consolePublicUrl;

    public DevConsoleRedirectController(
            @Value("${app.admin.console-public-url}") String consolePublicUrl) {
        this.consolePublicUrl = normalizeBase(consolePublicUrl);
    }

    @GetMapping({"/console", "/console/", "/console/**"})
    public void openConsole(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!consoleReady()) {
            writeUnavailablePage(response);
            return;
        }
        response.sendRedirect(targetUrl(consolePublicUrl, request.getRequestURI(), request.getQueryString()));
    }

    boolean consoleReady() {
        return portOpen(consolePublicUrl);
    }

    /**
     * Vite 默认只监听 localhost 的 IPv6；Java HttpClient 还会先走 IPv4，
     * 并且默认 HTTP/2 对 Vite 开发服务可能一直等不到响应。这里只检查端口是否在听。
     */
    static boolean portOpen(String publicUrl) {
        try {
            URI uri = URI.create(publicUrl);
            String host = uri.getHost();
            int port = uri.getPort();
            if (host == null || port <= 0) {
                return false;
            }
            Set<InetAddress> addresses = new LinkedHashSet<>();
            for (InetAddress address : InetAddress.getAllByName(host)) {
                addresses.add(address);
            }
            if ("localhost".equalsIgnoreCase(host)) {
                addresses.add(InetAddress.getByName("127.0.0.1"));
                addresses.add(InetAddress.getByName("::1"));
            }
            for (InetAddress address : addresses) {
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(address, port), PROBE_TIMEOUT_MS);
                    return true;
                } catch (IOException ignored) {
                    // 试下一个地址
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void writeUnavailablePage(HttpServletResponse response) throws IOException {
        String body = """
                <!DOCTYPE html>
                <html lang="zh-CN">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>请先启动管理端前端</title>
                    <style>
                        body { font-family: sans-serif; margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #f8fafc; color: #0f172a; }
                        main { max-width: 36rem; padding: 2rem; }
                        code { background: #e2e8f0; padding: 0.1rem 0.35rem; border-radius: 0.25rem; }
                        a { color: #2563eb; }
                    </style>
                </head>
                <body>
                <main>
                    <h1>请先启动管理端前端</h1>
                    <p>当前后端没有托管管理端页面。请在 <code>XrSigan-console</code> 目录执行 <code>npm run dev</code>，然后打开 <a href="%s/">%s/</a>。</p>
                    <p><a href="/">返回首页</a></p>
                </main>
                </body>
                </html>
                """.formatted(escapeHtml(consolePublicUrl), escapeHtml(consolePublicUrl));
        response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().write(body);
    }

    static String normalizeBase(String url) {
        String value = url == null ? "" : url.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    static String targetUrl(String publicUrl, String requestUri, String query) {
        String path = requestUri == null ? "/console" : requestUri;
        String suffix = path.startsWith("/console") ? path.substring("/console".length()) : "";
        if (suffix.isEmpty()) {
            suffix = "/";
        } else if (!suffix.startsWith("/")) {
            suffix = "/" + suffix;
        }
        String target = publicUrl + suffix;
        if (query != null && !query.isBlank()) {
            target += "?" + query;
        }
        return target;
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
