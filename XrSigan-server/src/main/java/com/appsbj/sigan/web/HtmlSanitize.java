package com.appsbj.sigan.web;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

import java.util.Locale;

/**
 * 门户富文本消毒，降低 CMS HTML 存储型 XSS 风险。
 * analytics 等需脚本的字段不应走此方法。
 */
public final class HtmlSanitize {

    private static final Safelist CONTENT = Safelist.relaxed()
            .addAttributes(":all", "class", "id")
            .addAttributes("a", "target", "rel")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addProtocols("img", "src", "http", "https", "data");

    private HtmlSanitize() {
    }

    public static String content(String html) {
        if (html == null || html.isBlank()) {
            return html;
        }
        String cleaned = Jsoup.clean(html, CONTENT);
        Document doc = Jsoup.parseBodyFragment(cleaned);
        for (Element link : doc.select("a[target]")) {
            if ("_blank".equalsIgnoreCase(link.attr("target"))) {
                link.attr("rel", "noopener noreferrer");
            }
        }
        for (Element img : doc.select("img[src]")) {
            String src = img.attr("src").trim();
            if (src.toLowerCase(Locale.ROOT).startsWith("data:") && !isSafeDataImage(src)) {
                img.removeAttr("src");
            }
        }
        return doc.body().html();
    }

    private static boolean isSafeDataImage(String src) {
        String lower = src.toLowerCase(Locale.ROOT);
        return lower.startsWith("data:image/png;base64,")
                || lower.startsWith("data:image/jpeg;base64,")
                || lower.startsWith("data:image/jpg;base64,")
                || lower.startsWith("data:image/gif;base64,")
                || lower.startsWith("data:image/webp;base64,");
    }
}
