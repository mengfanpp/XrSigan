package com.appsbj.sigan.ai.service;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 抓取公开网页正文，供知识库入库（仅 HTTP(S) + SSRF 防护）。
 * <p>
 * SPA 页面常无服务端正文：回退 title / meta / JSON-LD，避免「页面未解析到可用正文」。
 */
@Component
public class AiKnowledgeUrlFetcher {

    private static final int TIMEOUT_MS = 20_000;
    private static final int MAX_BODY_BYTES = 5 * 1024 * 1024;
    private static final int MAX_TEXT_CHARS = 400_000;
    private static final int MIN_BODY_CHARS = 40;
    private static final String USER_AGENT = "XrSigan-KnowledgeBot/1.0";
    private static final Pattern JSON_STRING = Pattern.compile("\"([^\"]{8,200})\"");

    public record FetchedPage(String url, String title, String markdown, boolean spaFallback) {
    }

    public FetchedPage fetch(String rawUrl) throws IOException {
        URI uri = validatePublicHttpUrl(rawUrl);
        Connection.Response response = null;
        URI finalUri = uri;
        try {
            for (int hop = 0; hop < 6; hop++) {
                response = Jsoup.connect(finalUri.toString())
                        .userAgent(USER_AGENT)
                        .timeout(TIMEOUT_MS)
                        .maxBodySize(MAX_BODY_BYTES)
                        .followRedirects(false)
                        .ignoreContentType(true)
                        .execute();
                int status = response.statusCode();
                if (status < 300 || status >= 400) {
                    break;
                }
                String location = response.header("Location");
                if (!StringUtils.hasText(location)) {
                    throw new IOException("抓取失败：跳转缺少 Location");
                }
                finalUri = validatePublicHttpUrl(finalUri.resolve(location.trim()).toString());
                if (hop == 5) {
                    throw new IOException("抓取失败：跳转次数过多");
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (IOException e) {
            throw new IOException("抓取失败：" + e.getMessage(), e);
        }
        if (response == null) {
            throw new IOException("抓取失败：没有响应");
        }
        finalUri = validatePublicHttpUrl(finalUri.toString());
        String contentType = response.contentType();
        if (contentType != null) {
            String ct = contentType.toLowerCase(Locale.ROOT);
            if (!(ct.contains("text/html")
                    || ct.contains("application/xhtml")
                    || ct.contains("text/plain")
                    || ct.contains("text/markdown"))) {
                throw new IllegalArgumentException("仅支持 HTML/纯文本页面，当前 Content-Type：" + contentType);
            }
            if (ct.contains("text/plain") || ct.contains("text/markdown")) {
                String body = response.body();
                if (!StringUtils.hasText(body)) {
                    throw new IllegalArgumentException("页面未解析到可用正文");
                }
                String title = finalUri.getHost() != null ? finalUri.getHost() : "web-page";
                return new FetchedPage(finalUri.toString(), title, truncateMarkdown("# " + title + "\n\n> 来源：" + finalUri + "\n\n" + body.trim()), false);
            }
        }

        Document doc = response.parse();
        doc.select("script:not([type=application/ld+json]), style, noscript, iframe, svg, canvas, template").remove();
        String title = firstNonBlank(
                doc.title(),
                metaContent(doc, "og:title"),
                metaContent(doc, "twitter:title"),
                finalUri.getHost());

        String bodyText = extractMainText(doc);
        boolean spaFallback = !StringUtils.hasText(bodyText) || bodyText.trim().length() < MIN_BODY_CHARS;
        List<String> sections = new ArrayList<>();
        if (!spaFallback) {
            sections.add(bodyText.trim());
        } else {
            String description = firstNonBlank(
                    metaContent(doc, "description"),
                    metaContent(doc, "og:description"),
                    metaContent(doc, "twitter:description"));
            String keywords = metaContent(doc, "keywords");
            List<String> ldTexts = extractJsonLdTexts(doc);
            if (StringUtils.hasText(description)) {
                sections.add(description.trim());
            }
            if (StringUtils.hasText(keywords)) {
                sections.add("关键词：" + keywords.trim());
            }
            sections.addAll(ldTexts);
            if (sections.isEmpty() && StringUtils.hasText(title)) {
                sections.add(title.trim());
            }
            if (sections.isEmpty()) {
                throw new IllegalArgumentException(
                        "页面未解析到可用正文（可能是需登录或前端渲染的 SPA）。可改抓带静态正文的文档页，或另存 Markdown 后上传。");
            }
        }

        StringBuilder markdown = new StringBuilder();
        markdown.append("# ").append(title).append("\n\n");
        markdown.append("> 来源：").append(finalUri).append("\n");
        if (spaFallback) {
            markdown.append("> 说明：页面为前端渲染（SPA），已用标题/摘要/结构化数据入库；完整正文需开放静态内容或导出文档上传。\n");
        }
        markdown.append("\n");
        for (String section : sections) {
            if (StringUtils.hasText(section)) {
                markdown.append(section.trim()).append("\n\n");
            }
        }
        return new FetchedPage(finalUri.toString(), title, truncateMarkdown(markdown.toString()), spaFallback);
    }

    private static String extractMainText(Document doc) {
        Element main = doc.selectFirst("article, main, [role=main], .post-content, .article-content, #content");
        Element root = main != null ? main : doc.body();
        if (root == null) {
            return "";
        }
        Element clone = root.clone();
        clone.select("nav, header, footer, aside, form, button").remove();
        return clone.text();
    }

    private static List<String> extractJsonLdTexts(Document doc) {
        Set<String> texts = new LinkedHashSet<>();
        Elements scripts = doc.select("script[type=application/ld+json]");
        for (Element script : scripts) {
            String raw = script.data();
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            Matcher matcher = JSON_STRING.matcher(raw);
            while (matcher.find()) {
                String value = matcher.group(1)
                        .replace("\\n", " ")
                        .replace("\\\"", "\"")
                        .trim();
                if (value.length() < 12) {
                    continue;
                }
                if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("#")) {
                    continue;
                }
                if (value.contains("@") && value.contains(".")) {
                    // email / id-ish
                    if (value.length() < 40) {
                        continue;
                    }
                }
                texts.add(value);
                if (texts.size() >= 30) {
                    break;
                }
            }
        }
        return new ArrayList<>(texts);
    }

    private static String metaContent(Document doc, String nameOrProperty) {
        Element byName = doc.selectFirst("meta[name=" + nameOrProperty + "]");
        if (byName != null && StringUtils.hasText(byName.attr("content"))) {
            return byName.attr("content").trim();
        }
        Element byProp = doc.selectFirst("meta[property=" + nameOrProperty + "]");
        if (byProp != null && StringUtils.hasText(byProp.attr("content"))) {
            return byProp.attr("content").trim();
        }
        return null;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static String truncateMarkdown(String markdown) {
        if (markdown == null) {
            return "";
        }
        if (markdown.length() <= MAX_TEXT_CHARS) {
            return markdown;
        }
        return markdown.substring(0, MAX_TEXT_CHARS) + "\n…(正文过长已截断)\n";
    }

    public static URI validatePublicHttpUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            throw new IllegalArgumentException("请填写 URL");
        }
        String trimmed = rawUrl.trim();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("URL 格式无效");
        }
        String scheme = uri.getScheme();
        if (scheme == null
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("仅支持 http/https");
        }
        String host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            throw new IllegalArgumentException("URL 缺少主机名");
        }
        String hostLower = host.toLowerCase(Locale.ROOT);
        if ("localhost".equals(hostLower)
                || hostLower.endsWith(".localhost")
                || hostLower.endsWith(".local")
                || "metadata.google.internal".equals(hostLower)) {
            throw new IllegalArgumentException("不允许访问本地或元数据地址");
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new IllegalArgumentException("无法解析主机：" + host);
            }
            for (InetAddress address : addresses) {
                if (address.isAnyLocalAddress()
                        || address.isLoopbackAddress()
                        || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress()
                        || address.isMulticastAddress()
                        || isUniqueLocalIpv6(address)) {
                    throw new IllegalArgumentException("不允许访问内网或本地地址：" + host);
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("无法校验主机：" + host + " — " + e.getMessage());
        }
        return uri.normalize();
    }

    private static boolean isUniqueLocalIpv6(InetAddress address) {
        byte[] bytes = address.getAddress();
        return bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;
    }
}
