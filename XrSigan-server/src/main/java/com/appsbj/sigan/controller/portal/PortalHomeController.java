package com.appsbj.sigan.controller.portal;

import com.appsbj.sigan.cms.entity.CmsBanner;
import com.appsbj.sigan.cms.model.CmsSiteSettings;
import com.appsbj.sigan.cms.service.CmsArticleService;
import com.appsbj.sigan.cms.service.CmsBannerService;
import com.appsbj.sigan.cms.service.CmsSiteSettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;

/**
 * 门户首页。仅 {@code app.portal.serves-home=true} 时注册，避免与 {@code RootRedirectController} 争抢 {@code /}。
 */
@ConditionalOnCmsEnabled
@ConditionalOnProperty(prefix = "app.portal", name = "serves-home", havingValue = "true")
@Controller
@RequestMapping("${app.portal.base-path:/}")
public class PortalHomeController extends BasePortalController {

    @Autowired
    private CmsSiteSettingsService siteSettingsService;
    @Autowired
    private CmsBannerService bannerService;
    @Autowired
    private CmsArticleService articleService;

    @GetMapping({"", "/"})
    public String index(Model model) {
        CmsSiteSettings site = siteSettingsService.getOrCreate();
        CmsPortalModelAdvice.applySeo(model, site, site.getSiteName(), site.getSlogan());
        model.addAttribute("pageTitle", site.getSiteName());
        var banners = bannerService.listPublishedByPosition(CmsBanner.POSITION_HOME);
        banners.forEach(banner -> banner.setLinkUrl(
                com.appsbj.sigan.cms.service.CmsSafeUrl.safeOrEmpty(banner.getLinkUrl())));
        model.addAttribute("banners", banners);
        model.addAttribute("latestArticles", articleService.listLatestPublished(6));
        return "portal/index";
    }
}
