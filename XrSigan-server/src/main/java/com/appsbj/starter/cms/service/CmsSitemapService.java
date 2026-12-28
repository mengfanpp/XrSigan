package com.appsbj.starter.cms.service;

import com.appsbj.starter.cms.model.CmsSitemapEntry;

import java.util.List;

/**
 * 生成门户 XML 站点地图（/sitemap.xml）。
 */
public interface CmsSitemapService {

    /**
     * @param baseUrl 站点根 URL，不含尾部斜杠，如 https://www.example.com
     */
    List<CmsSitemapEntry> buildEntries(String baseUrl);

    String buildXml(String baseUrl);
}
