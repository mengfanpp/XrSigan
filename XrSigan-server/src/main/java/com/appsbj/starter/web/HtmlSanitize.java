package com.appsbj.starter.web;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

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
        return Jsoup.clean(html, CONTENT);
    }
}
