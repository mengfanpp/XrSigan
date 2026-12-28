package com.appsbj.starter.controller.portal;

import com.appsbj.starter.cms.config.PortalPathProperties;
import com.appsbj.starter.cms.dto.CmsMenuItemView;
import com.appsbj.starter.cms.entity.CmsArticle;
import com.appsbj.starter.cms.entity.CmsFaq;
import com.appsbj.starter.cms.entity.CmsLink;
import com.appsbj.starter.cms.entity.CmsPage;
import com.appsbj.starter.cms.model.CmsSiteSettings;
import com.appsbj.starter.cms.service.CmsFaqService;
import com.appsbj.starter.cms.service.CmsLinkService;
import com.appsbj.starter.cms.service.CmsMenuService;
import com.appsbj.starter.cms.service.CmsPageService;
import com.appsbj.starter.cms.service.CmsSiteSettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@ControllerAdvice(basePackages = "com.appsbj.starter.controller.portal")
public class CmsPortalModelAdvice {

    @Autowired
    private CmsSiteSettingsService siteSettingsService;
    @Autowired
    private CmsMenuService menuService;
    @Autowired
    private CmsLinkService linkService;
    @Autowired
    private PortalPathProperties portalPaths;

    @ModelAttribute("site")
    public CmsSiteSettings site() {
        return siteSettingsService.getOrCreate();
    }

    @ModelAttribute("headerMenu")
    public List<CmsMenuItemView> headerMenu() {
        try {
            return menuService.buildMenuTree("header");
        } catch (Exception e) {
            return List.of();
        }
    }

    @ModelAttribute("footerMenu")
    public List<CmsMenuItemView> footerMenu() {
        try {
            return menuService.buildMenuTree("footer");
        } catch (Exception e) {
            return List.of();
        }
    }

    @ModelAttribute("footerLinks")
    public List<CmsLink> footerLinks() {
        return linkService.listPublished();
    }

    @ModelAttribute("portalPaths")
    public PortalPathProperties portalPathProperties() {
        return portalPaths;
    }

    /** 注入 SEO 与页面标题到 Model */
    public static void applySeo(Model model, CmsSiteSettings site, String pageTitle, String pageDescription) {
        String title = pageTitle != null && !pageTitle.isBlank()
                ? pageTitle + " - " + site.getSiteName()
                : (site.getDefaultSeoTitle() != null ? site.getDefaultSeoTitle() : site.getSiteName());
        String description = pageDescription != null && !pageDescription.isBlank()
                ? pageDescription
                : site.getDefaultSeoDescription();
        model.addAttribute("seoTitle", title);
        model.addAttribute("seoDescription", description);
        model.addAttribute("seoKeywords", site.getDefaultSeoKeywords());
        model.addAttribute("ogImage", site.getDefaultOgImage());
    }

    public static void applyPageSeo(Model model, CmsSiteSettings site, CmsPage page) {
        model.addAttribute("seoTitle", page.resolveSeoTitle() + " - " + site.getSiteName());
        String desc = page.resolveSeoDescription();
        if (desc == null || desc.isBlank()) {
            desc = site.getDefaultSeoDescription();
        }
        model.addAttribute("seoDescription", desc);
        model.addAttribute("seoKeywords", page.getSeoKeywords() != null ? page.getSeoKeywords() : site.getDefaultSeoKeywords());
        model.addAttribute("ogImage", page.getOgImage() != null ? page.getOgImage() : site.getDefaultOgImage());
        model.addAttribute("noIndex", Boolean.TRUE.equals(page.getNoIndex()));
    }

    public static void applyArticleSeo(Model model, CmsSiteSettings site, CmsArticle article) {
        model.addAttribute("seoTitle", article.resolveSeoTitle() + " - " + site.getSiteName());
        String desc = article.resolveSeoDescription();
        if (desc == null || desc.isBlank()) {
            desc = site.getDefaultSeoDescription();
        }
        model.addAttribute("seoDescription", desc);
        model.addAttribute("seoKeywords", article.getSeoKeywords() != null ? article.getSeoKeywords() : site.getDefaultSeoKeywords());
        String og = article.getOgImage();
        if (og == null || og.isBlank()) {
            og = article.getCoverImageUrl();
        }
        if (og == null || og.isBlank()) {
            og = site.getDefaultOgImage();
        }
        model.addAttribute("ogImage", og);
        model.addAttribute("noIndex", Boolean.TRUE.equals(article.getNoIndex()));
    }
}
