package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.cms.config.PortalPathProperties;
import com.appsbj.starter.cms.entity.CmsArticle;
import com.appsbj.starter.cms.entity.CmsPage;
import com.appsbj.starter.cms.model.CmsSitemapEntry;
import com.appsbj.starter.cms.service.CmsPageService;
import com.appsbj.starter.cms.service.CmsArticleService;
import com.appsbj.starter.cms.service.CmsSitemapService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsSitemapServiceImpl implements CmsSitemapService {

    private static final String URLSET_NS = "http://www.sitemaps.org/schemas/sitemap/0.9";

    @Autowired
    private CmsPageService pageService;
    @Autowired
    private CmsArticleService articleService;
    @Autowired
    private PortalPathProperties portalPaths;

    @Override
    @Transactional(readOnly = true)
    public List<CmsSitemapEntry> buildEntries(String baseUrl) {
        String root = normalizeBaseUrl(baseUrl);
        Map<String, CmsSitemapEntry> byLoc = new LinkedHashMap<>();

        putEntry(byLoc, root + portalPaths.path("/"), null, "weekly", 1.0);
        putEntry(byLoc, root + portalPaths.path("/faq"), null, "weekly", 0.7);
        putEntry(byLoc, root + portalPaths.path("/links"), null, "monthly", 0.5);
        putEntry(byLoc, root + portalPaths.path("/articles"), null, "daily", 0.8);
        putEntry(byLoc, root + portalPaths.path("/sitemap"), null, "monthly", 0.4);

        for (CmsPage page : pageService.listPublished()) {
            if (Boolean.TRUE.equals(page.getNoIndex())) {
                continue;
            }
            String path = portalPaths.pagePath(page.getSlug());
            double priority = priorityForSlug(page.getSlug());
            putEntry(byLoc, root + path, toLocalDate(page.getUpdatedAt()), "monthly", priority);
        }

        for (CmsArticle article : articleService.listAllPublished()) {
            if (Boolean.TRUE.equals(article.getNoIndex())) {
                continue;
            }
            putEntry(byLoc, root + portalPaths.articlePath(article.getSlug()),
                    toLocalDate(article.getUpdatedAt()), "weekly", 0.7);
        }

        return new ArrayList<>(byLoc.values());
    }

    @Override
    @Transactional(readOnly = true)
    public String buildXml(String baseUrl) {
        StringBuilder xml = new StringBuilder(512);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"").append(URLSET_NS).append("\">\n");
        for (CmsSitemapEntry entry : buildEntries(baseUrl)) {
            xml.append("  <url>\n");
            xml.append("    <loc>").append(escapeXml(entry.getLoc())).append("</loc>\n");
            if (entry.getLastmod() != null) {
                xml.append("    <lastmod>").append(entry.getLastmod()).append("</lastmod>\n");
            }
            if (entry.getChangefreq() != null) {
                xml.append("    <changefreq>").append(entry.getChangefreq()).append("</changefreq>\n");
            }
            if (entry.getPriority() != null) {
                xml.append("    <priority>").append(formatPriority(entry.getPriority())).append("</priority>\n");
            }
            xml.append("  </url>\n");
        }
        xml.append("</urlset>");
        return xml.toString();
    }

    private static double priorityForSlug(String slug) {
        return switch (slug) {
            case "about", "contact" -> 0.8;
            default -> 0.6;
        };
    }

    private static void putEntry(
            Map<String, CmsSitemapEntry> byLoc,
            String loc,
            LocalDate lastmod,
            String changefreq,
            double priority) {
        CmsSitemapEntry existing = byLoc.get(loc);
        if (existing == null) {
            byLoc.put(loc, new CmsSitemapEntry(loc, lastmod, changefreq, priority));
            return;
        }
        if (lastmod != null && (existing.getLastmod() == null || lastmod.isAfter(existing.getLastmod()))) {
            existing.setLastmod(lastmod);
        }
    }

    private static String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "";
        }
        return baseUrl.trim().replaceAll("/+$", "");
    }

    private static LocalDate toLocalDate(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.toLocalDate();
    }

    private static String formatPriority(double priority) {
        return String.format(java.util.Locale.ROOT, "%.1f", priority);
    }

    static String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
