package com.appsbj.sigan.controller.portal;

import com.appsbj.sigan.cms.entity.CmsArticle;
import com.appsbj.sigan.cms.entity.CmsFaq;
import com.appsbj.sigan.cms.entity.CmsLink;
import com.appsbj.sigan.cms.entity.CmsPage;
import com.appsbj.sigan.cms.model.CmsSiteSettings;
import com.appsbj.sigan.cms.service.CmsArticleService;
import com.appsbj.sigan.cms.service.CmsFaqService;
import com.appsbj.sigan.cms.service.CmsLinkService;
import com.appsbj.sigan.cms.service.CmsPageService;
import com.appsbj.sigan.cms.service.CmsSiteSettingsService;
import com.appsbj.sigan.web.HtmlSanitize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Controller
@RequestMapping("${app.portal.base-path:/}")
public class PortalController extends BasePortalController {

    @Autowired
    private CmsSiteSettingsService siteSettingsService;
    @Autowired
    private CmsPageService pageService;
    @Autowired
    private CmsFaqService faqService;
    @Autowired
    private CmsLinkService linkService;
    @Autowired
    private CmsArticleService articleService;

    @GetMapping("articles")
    public String articles(@RequestParam(required = false) String category,
                           @RequestParam(defaultValue = "0") int page,
                           Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        String cat = normalizeCategory(category);
        var articles = articleService.listPublished(cat, PageRequest.of(page, 10));
        CmsPortalModelAdvice.applySeo(model, site, "资讯中心", "企业新闻、公告与文章");
        model.addAttribute("articles", articles);
        model.addAttribute("category", cat == null ? "" : cat);
        model.addAttribute("pageTitle", "资讯中心");
        return "portal/articles/list";
    }

    @GetMapping("articles/{slug}")
    public String articleDetail(@PathVariable String slug, Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        CmsArticle article = articleService.findPublishedBySlug(slug)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "文章不存在"));
        CmsPortalModelAdvice.applyArticleSeo(model, site, article);
        article.setContent(HtmlSanitize.content(article.getContent()));
        model.addAttribute("article", article);
        model.addAttribute("pageTitle", article.getTitle());
        return "portal/articles/detail";
    }

    @GetMapping("about")
    public String about(Model model) {
        return renderPage(model, "about", "portal/page");
    }

    @GetMapping("contact")
    public String contact(Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        pageService.findPublishedBySlug("contact").ifPresent(page -> {
            CmsPortalModelAdvice.applyPageSeo(model, site, page);
            page.setContent(HtmlSanitize.content(page.getContent()));
            model.addAttribute("page", page);
        });
        if (!model.containsAttribute("pageTitle")) {
            CmsPortalModelAdvice.applySeo(model, site, "联系我们", "联系方式");
            model.addAttribute("pageTitle", "联系我们");
        }
        return "portal/contact";
    }

    @GetMapping("faq")
    public String faq(Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        List<CmsFaq> faqs = faqService.listPublished();
        faqs.forEach(faq -> faq.setAnswer(HtmlSanitize.content(faq.getAnswer())));
        CmsPortalModelAdvice.applySeo(model, site, "常见问题", "常见问题解答");
        model.addAttribute("faqs", faqs);
        model.addAttribute("pageTitle", "常见问题");
        return "portal/faq";
    }

    @GetMapping("links")
    public String links(Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        List<CmsLink> links = linkService.listPublished();
        links.forEach(link -> link.setUrl(com.appsbj.sigan.cms.service.CmsSafeUrl.safeOrEmpty(link.getUrl())));
        CmsPortalModelAdvice.applySeo(model, site, "友情链接", "合作伙伴与友情链接");
        model.addAttribute("links", links);
        model.addAttribute("pageTitle", "友情链接");
        return "portal/links";
    }

    @GetMapping("page/{slug}")
    public String customPage(@PathVariable String slug, Model model) {
        return renderPage(model, slug, "portal/page");
    }

    @GetMapping("sitemap")
    public String sitemap(Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        List<CmsPage> pages = pageService.listPublished();
        CmsPortalModelAdvice.applySeo(model, site, "网站地图", "本站页面导航");
        model.addAttribute("pages", pages);
        model.addAttribute("pageTitle", "网站地图");
        return "portal/sitemap";
    }

    private String renderPage(Model model, String slug, String viewName) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        CmsPage page = pageService.findPublishedBySlug(slug)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "页面不存在"));
        CmsPortalModelAdvice.applyPageSeo(model, site, page);
        page.setContent(HtmlSanitize.content(page.getContent()));
        model.addAttribute("page", page);
        model.addAttribute("pageTitle", page.getTitle());
        return viewName;
    }

    private static String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        return switch (category.trim()) {
            case "news", "notice", "article" -> category.trim();
            default -> null;
        };
    }
}
