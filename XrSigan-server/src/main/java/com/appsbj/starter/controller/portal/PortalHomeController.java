package com.appsbj.starter.controller.portal;

import com.appsbj.starter.cms.entity.CmsBanner;
import com.appsbj.starter.cms.model.CmsSiteSettings;
import com.appsbj.starter.cms.service.CmsArticleService;
import com.appsbj.starter.cms.service.CmsBannerService;
import com.appsbj.starter.cms.service.CmsSiteSettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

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
        model.addAttribute("banners", bannerService.listPublishedByPosition(CmsBanner.POSITION_HOME));
        model.addAttribute("latestArticles", articleService.listLatestPublished(6));
        return "portal/index";
    }
}
