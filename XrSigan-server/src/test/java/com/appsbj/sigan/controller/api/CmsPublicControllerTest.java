package com.appsbj.sigan.controller.api;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.sigan.cms.entity.CmsArticle;
import com.appsbj.sigan.cms.entity.CmsFaq;
import com.appsbj.sigan.cms.entity.CmsPage;
import com.appsbj.sigan.cms.model.CmsSiteSettings;
import com.appsbj.sigan.cms.service.CmsArticleService;
import com.appsbj.sigan.cms.service.CmsBannerService;
import com.appsbj.sigan.cms.service.CmsFaqService;
import com.appsbj.sigan.cms.service.CmsPageService;
import com.appsbj.sigan.cms.service.CmsSiteSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CmsPublicControllerTest {

    @Mock private CmsSiteSettingsService siteSettingsService;
    @Mock private CmsBannerService bannerService;
    @Mock private CmsArticleService articleService;
    @Mock private CmsPageService pageService;
    @Mock private CmsFaqService faqService;

    @InjectMocks
    private CmsPublicController controller;

    private CmsArticle article;

    @BeforeEach
    void setUp() {
        article = new CmsArticle();
        article.setSlug("welcome");
        article.setTitle("欢迎");
        article.setSummary("摘要");
        article.setContent("<p>正文</p><script>alert(1)</script>");
        article.setCategory(CmsArticle.CATEGORY_NEWS);
    }

    @Test
    void articleListOmitsContentAndCapsPageSize() {
        when(articleService.listPublished(isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(article), PageRequest.of(0, 50), 1));

        ResponseEntity<ApiResponse<Map<String, Object>>> response =
                controller.articles(null, -3, 200);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(articleService).listPublished(isNull(), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(50, pageable.getValue().getPageSize());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) response.getBody().getData().get("items");
        assertEquals(1, items.size());
        assertFalse(items.get(0).containsKey("content"));
        assertEquals("新闻", items.get(0).get("categoryLabel"));
    }

    @Test
    void articleDetailSanitizesHtml() {
        when(articleService.findPublishedBySlug("welcome")).thenReturn(Optional.of(article));

        Map<String, Object> data = controller.article("welcome").getBody().getData();
        String content = (String) data.get("content");
        assertTrue(content.contains("正文"));
        assertFalse(content.contains("script"));
    }

    @Test
    void missingArticleReturnsNotFound() {
        when(articleService.findPublishedBySlug("missing")).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.article("missing"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void missingPageReturnsNotFound() {
        when(pageService.findPublishedBySlug("missing")).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.page("missing"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void knownCategoryIsPassedThrough() {
        when(articleService.listPublished(eq(CmsArticle.CATEGORY_NOTICE), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        controller.articles("Notice", 0, 10);
        verify(articleService).listPublished(eq(CmsArticle.CATEGORY_NOTICE), any(Pageable.class));
    }

    @Test
    void unknownCategoryIsRejected() {
        assertThrows(ValidationException.class, () -> controller.articles("unknown", 0, 10));
    }

    @Test
    void pageAndFaqSanitizeHtml() {
        CmsPage page = new CmsPage();
        page.setSlug("about");
        page.setTitle("关于我们");
        page.setContent("<p>简介</p><script>alert(1)</script>");
        when(pageService.findPublishedBySlug("about")).thenReturn(Optional.of(page));

        String pageContent = (String) controller.page("about").getBody().getData().get("content");
        assertTrue(pageContent.contains("简介"));
        assertFalse(pageContent.contains("script"));

        CmsFaq faq = new CmsFaq();
        faq.setQuestion("如何联系？");
        faq.setAnswer("<p>请致电</p><script>alert(1)</script>");
        faq.setCategory("通用");
        when(faqService.listPublished()).thenReturn(List.of(faq));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> faqs = controller.faqs().getBody().getData();
        String answer = (String) faqs.get(0).get("answer");
        assertTrue(answer.contains("请致电"));
        assertFalse(answer.contains("script"));
    }

    @Test
    void siteOmitsPrivateSettings() {
        CmsSiteSettings site = new CmsSiteSettings();
        site.setSiteName("示例科技");
        site.setSlogan("数字化");
        site.setContactPhone("400-000-0000");
        site.setMapEmbedUrl("https://maps.example/embed");
        site.setAnalyticsCode("<script>track()</script>");
        site.setGoogleAnalyticsId("G-TEST");
        site.setBaiduSiteVerification("baidu-token");
        when(siteSettingsService.getOrCreate()).thenReturn(site);

        Map<String, Object> data = controller.site().getBody().getData();
        assertEquals("示例科技", data.get("siteName"));
        assertEquals("400-000-0000", data.get("contactPhone"));
        assertFalse(data.containsKey("mapEmbedUrl"));
        assertFalse(data.containsKey("analyticsCode"));
        assertFalse(data.containsKey("googleAnalyticsId"));
        assertFalse(data.containsKey("baiduSiteVerification"));
    }

    @Test
    void controllerIsConditionalOnCms() {
        ConditionalOnCmsEnabled enabled = CmsPublicController.class.getAnnotation(ConditionalOnCmsEnabled.class);
        assertNotNull(enabled);
        ConditionalOnProperty property = ConditionalOnCmsEnabled.class.getAnnotation(ConditionalOnProperty.class);
        assertEquals("app.cms", property.prefix());
        assertEquals("enabled", property.name()[0]);
        assertEquals("true", property.havingValue());
    }

    @Test
    void controllerIsAbsentWhenCmsDisabled() {
        new ApplicationContextRunner()
                .withUserConfiguration(CmsPublicController.class)
                .withPropertyValues("app.cms.enabled=false")
                .run(context -> assertFalse(context.containsBean("cmsPublicController")));
    }

    @Test
    void controllerLoadsWhenCmsEnabled() {
        new ApplicationContextRunner()
                .withBean(CmsSiteSettingsService.class, () -> siteSettingsService)
                .withBean(CmsBannerService.class, () -> bannerService)
                .withBean(CmsArticleService.class, () -> articleService)
                .withBean(CmsPageService.class, () -> pageService)
                .withBean(CmsFaqService.class, () -> faqService)
                .withUserConfiguration(CmsPublicController.class)
                .withPropertyValues("app.cms.enabled=true")
                .run(context -> assertTrue(context.containsBean("cmsPublicController")));
    }
}
