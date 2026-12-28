package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.cms.config.PortalPathProperties;
import com.appsbj.starter.cms.entity.CmsPage;
import com.appsbj.starter.cms.service.CmsPageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CmsSitemapServiceImplTest {

    @Mock
    private CmsPageService pageService;

    @Mock
    private com.appsbj.starter.cms.service.CmsArticleService articleService;

    @Mock
    private PortalPathProperties portalPaths;

    @InjectMocks
    private CmsSitemapServiceImpl sitemapService;

    private CmsPage aboutPage;
    private CmsPage customPage;
    private CmsPage hiddenPage;

    @BeforeEach
    void setUp() {
        aboutPage = publishedPage("about", "关于我们");
        customPage = publishedPage("product", "产品介绍");
        hiddenPage = publishedPage("draft", "草稿");
        hiddenPage.setNoIndex(true);
    }

    private void stubPortalPaths() {
        when(portalPaths.path("/")).thenReturn("/");
        when(portalPaths.path("/faq")).thenReturn("/faq");
        when(portalPaths.path("/links")).thenReturn("/links");
        when(portalPaths.path("/sitemap")).thenReturn("/sitemap");
        when(portalPaths.path("/articles")).thenReturn("/articles");
    }

    @Test
    void buildXml_includesStaticRoutesAndPublishedPages() {
        stubPortalPaths();
        when(portalPaths.pagePath("about")).thenReturn("/about");
        when(portalPaths.pagePath("product")).thenReturn("/page/product");
        when(pageService.listPublished()).thenReturn(List.of(aboutPage, customPage, hiddenPage));
        when(articleService.listAllPublished()).thenReturn(List.of());

        String xml = sitemapService.buildXml("https://www.example.com");

        assertTrue(xml.contains("<loc>https://www.example.com/</loc>"));
        assertTrue(xml.contains("<loc>https://www.example.com/about</loc>"));
        assertTrue(xml.contains("<loc>https://www.example.com/page/product</loc>"));
        assertTrue(xml.contains("<loc>https://www.example.com/faq</loc>"));
        assertTrue(!xml.contains("/page/about</loc>"));
        assertTrue(!xml.contains("/page/draft</loc>"));
    }

    @Test
    void buildEntries_deduplicatesStaticAndPageRoutes() {
        stubPortalPaths();
        when(portalPaths.pagePath("about")).thenReturn("/about");
        when(pageService.listPublished()).thenReturn(List.of(aboutPage));
        when(articleService.listAllPublished()).thenReturn(List.of());

        var entries = sitemapService.buildEntries("https://www.example.com");

        long aboutCount = entries.stream()
                .filter(e -> e.getLoc().endsWith("/about"))
                .count();
        assertEquals(1, aboutCount);
    }

    @Test
    void escapeXml_escapesSpecialCharacters() {
        assertEquals("a&amp;b", CmsSitemapServiceImpl.escapeXml("a&b"));
    }

    private static CmsPage publishedPage(String slug, String title) {
        CmsPage page = new CmsPage();
        page.setId(UUID.randomUUID());
        page.setSlug(slug);
        page.setTitle(title);
        page.setContent("content");
        page.setStatus(BaseObj.ENABLED);
        page.setUpdatedAt(LocalDateTime.of(2025, 6, 1, 10, 0));
        return page;
    }
}
