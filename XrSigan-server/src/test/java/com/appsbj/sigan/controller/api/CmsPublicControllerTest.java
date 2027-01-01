package com.appsbj.sigan.controller.api;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.cms.entity.CmsArticle;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
                controller.articles("unknown", -3, 200);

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
    void missingArticleThrows() {
        when(articleService.findPublishedBySlug("missing")).thenReturn(Optional.empty());
        assertThrows(ValidationException.class, () -> controller.article("missing"));
    }

    @Test
    void knownCategoryIsPassedThrough() {
        when(articleService.listPublished(eq(CmsArticle.CATEGORY_NOTICE), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        controller.articles("notice", 0, 10);
        verify(articleService).listPublished(eq(CmsArticle.CATEGORY_NOTICE), any(Pageable.class));
    }
}
