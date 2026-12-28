package com.appsbj.starter.controller.portal;

import com.appsbj.starter.cms.model.CmsSiteSettings;
import com.appsbj.starter.cms.service.CmsSiteSettingsService;
import com.appsbj.starter.cms.service.CmsSitemapService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

/**
 * 搜索引擎 XML 站点地图（sitemaps.org 协议）。
 */
@ConditionalOnCmsEnabled
@RestController
public class SitemapController {

    @Autowired
    private CmsSitemapService sitemapService;
    @Autowired
    private CmsSiteSettingsService siteSettingsService;

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemap(HttpServletRequest request) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        String baseUrl = resolveBaseUrl(site.getSiteUrl(), request);
        String xml = sitemapService.buildXml(baseUrl);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/xml;charset=UTF-8"))
                .body(xml);
    }

    static String resolveBaseUrl(String configuredSiteUrl, HttpServletRequest request) {
        if (configuredSiteUrl != null && !configuredSiteUrl.isBlank()) {
            return configuredSiteUrl.trim().replaceAll("/+$", "");
        }
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        StringBuilder url = new StringBuilder(scheme).append("://").append(host);
        if (("http".equals(scheme) && port != 80) || ("https".equals(scheme) && port != 443)) {
            url.append(':').append(port);
        }
        return url.toString();
    }
}
