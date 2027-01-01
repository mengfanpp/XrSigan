package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.base.exception.ValidationException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 站点统计代码只接受百度统计、CNZZ 和 51.la 的官方脚本。
 * 保存和门户输出时重建片段，避免把任意 HTML 注入页面。
 */
public final class CmsAnalyticsSanitizer {

    private static final int MAX_LENGTH = 8000;

    private static final Pattern BAIDU = Pattern.compile("hm\\.baidu\\.com/hm\\.js\\?([A-Za-z0-9]{16,64})");
    private static final Pattern BAIDU_ID_ONLY = Pattern.compile("^[A-Fa-f0-9]{32}$");
    private static final Pattern CNZZ = Pattern.compile(
            "(?:https?:)?//((?:s\\d+|v1)\\.cnzz\\.com)/(?:z_)?stat\\.php\\?([^\"'\\s<>]+)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CNZZ_ID = Pattern.compile("(?:^|&)id=(\\d{4,16})");
    private static final Pattern CNZZ_WEB_ID = Pattern.compile("(?:^|&)web_id=(\\d{4,16})");
    private static final Pattern LA_SDK = Pattern.compile("(?:https?:)?//sdk\\.51\\.la/", Pattern.CASE_INSENSITIVE);
    private static final Pattern LA_ID = Pattern.compile(
            "\\bid\\s*[:=]\\s*['\"]([A-Za-z0-9]{4,64})['\"]", Pattern.CASE_INSENSITIVE);
    private static final Pattern LA_CK = Pattern.compile(
            "\\bck\\s*[:=]\\s*['\"]([A-Za-z0-9]{4,64})['\"]", Pattern.CASE_INSENSITIVE);
    private static final Pattern DANGEROUS = Pattern.compile(
            "(?i)(<iframe|<object|<embed|<img|<svg|<link|<meta|onerror\\s*=|onload\\s*=|javascript:|document\\.cookie|document\\.write|eval\\s*\\(|fromcharcode|innerhtml)");

    private CmsAnalyticsSanitizer() {
    }

    public static String sanitizeForSave(String raw) {
        String input = raw == null ? "" : raw.trim();
        if (input.isEmpty()) {
            return "";
        }
        if (input.length() > MAX_LENGTH) {
            throw ValidationException.format("统计代码过长");
        }
        if (DANGEROUS.matcher(input).find()) {
            throw ValidationException.format("统计代码包含不允许的内容");
        }
        String rebuilt = rebuild(input);
        if (rebuilt.isEmpty()) {
            throw ValidationException.format("统计代码仅支持百度统计、CNZZ 或 51.la 的官方脚本");
        }
        return rebuilt;
    }

    public static String sanitizeForOutput(String stored) {
        if (stored == null || stored.isBlank()) {
            return "";
        }
        return rebuild(stored);
    }

    private static String rebuild(String input) {
        List<String> snippets = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        if (BAIDU_ID_ONLY.matcher(input).matches()) {
            snippets.add(baiduSnippet(input));
            return snippets.get(0);
        }

        Matcher baidu = BAIDU.matcher(input);
        while (baidu.find()) {
            String id = baidu.group(1);
            if (seen.add("baidu:" + id)) {
                snippets.add(baiduSnippet(id));
            }
        }

        Matcher cnzz = CNZZ.matcher(input);
        while (cnzz.find()) {
            String host = cnzz.group(1).toLowerCase(Locale.ROOT);
            String query = cnzz.group(2);
            Matcher idMatcher = CNZZ_ID.matcher("&" + query);
            if (!idMatcher.find()) {
                continue;
            }
            String id = idMatcher.group(1);
            Matcher webMatcher = CNZZ_WEB_ID.matcher("&" + query);
            String webId = webMatcher.find() ? webMatcher.group(1) : id;
            String key = "cnzz:" + host + ":" + id + ":" + webId;
            if (seen.add(key)) {
                snippets.add(cnzzSnippet(host, id, webId));
            }
        }

        if (LA_SDK.matcher(input).find()) {
            Matcher idMatcher = LA_ID.matcher(input);
            Matcher ckMatcher = LA_CK.matcher(input);
            if (idMatcher.find() && ckMatcher.find() && seen.add("51la:" + idMatcher.group(1))) {
                snippets.add(laSnippet(idMatcher.group(1), ckMatcher.group(1)));
            }
        }

        return String.join("\n", snippets);
    }

    private static String baiduSnippet(String id) {
        return "<script>\n"
                + "var _hmt = _hmt || [];\n"
                + "(function() {\n"
                + "  var hm = document.createElement(\"script\");\n"
                + "  hm.src = \"https://hm.baidu.com/hm.js?" + id + "\";\n"
                + "  var s = document.getElementsByTagName(\"script\")[0];\n"
                + "  s.parentNode.insertBefore(hm, s);\n"
                + "})();\n"
                + "</script>";
    }

    private static String cnzzSnippet(String host, String id, String webId) {
        return "<script src=\"https://" + host + "/z_stat.php?id=" + id + "&web_id=" + webId + "\"></script>";
    }

    private static String laSnippet(String id, String ck) {
        return "<script charset=\"UTF-8\" id=\"LA_COLLECT\" src=\"https://sdk.51.la/js-sdk-pro.min.js\"></script>\n"
                + "<script>window.LA&&LA.init({id:\"" + id + "\",ck:\"" + ck + "\"})</script>";
    }
}
