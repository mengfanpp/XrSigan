package com.appsbj.starter.cms.config;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.cms.dto.CmsSiteSettingsFormRequest;
import com.appsbj.starter.cms.entity.CmsArticle;
import com.appsbj.starter.cms.entity.CmsBanner;
import com.appsbj.starter.cms.entity.CmsFaq;
import com.appsbj.starter.cms.entity.CmsLink;
import com.appsbj.starter.cms.entity.CmsMenu;
import com.appsbj.starter.cms.entity.CmsMenuItem;
import com.appsbj.starter.cms.entity.CmsPage;
import com.appsbj.starter.cms.repository.CmsArticleRepository;
import com.appsbj.starter.cms.repository.CmsBannerRepository;
import com.appsbj.starter.cms.repository.CmsFaqRepository;
import com.appsbj.starter.cms.repository.CmsLinkRepository;
import com.appsbj.starter.cms.repository.CmsMenuItemRepository;
import com.appsbj.starter.cms.repository.CmsMenuRepository;
import com.appsbj.starter.cms.repository.CmsPageRepository;
import com.appsbj.starter.cms.service.impl.CmsSiteSettingsServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

/**
 * CMS 种子数据初始化（首次启动时写入默认站点、菜单、页面等）。
 */
@ConditionalOnCmsEnabled
@Component
@Order(5)
public class CmsSeedInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(CmsSeedInitializer.class);

    @Autowired
    private CmsSiteSettingsServiceImpl siteSettingsService;
    @Autowired
    private CmsMenuRepository menuRepository;
    @Autowired
    private CmsMenuItemRepository menuItemRepository;
    @Autowired
    private CmsPageRepository pageRepository;
    @Autowired
    private CmsFaqRepository faqRepository;
    @Autowired
    private CmsLinkRepository linkRepository;
    @Autowired
    private CmsArticleRepository articleRepository;
    @Autowired
    private CmsBannerRepository bannerRepository;
    @Autowired
    private PortalPathProperties portalPaths;

    @Override
    @Transactional
    public void run(String... args) {
        if (!siteSettingsService.hasAnySiteConfig()) {
            logger.info("初始化 CMS 站点配置（system_configs JSON）...");
            seedSiteSettings();
        }
        if (menuRepository.count() == 0) {
            logger.info("初始化 CMS 菜单与内容种子数据...");
            seedMenus();
            seedPages();
            seedArticles();
            seedBanners();
            seedFaqs();
            seedLinks();
            logger.info("CMS 种子数据初始化完成");
        }
    }

    private void seedSiteSettings() {
        CmsSiteSettingsFormRequest form = new CmsSiteSettingsFormRequest();
        form.setSiteName("示例科技有限公司");
        form.setCompanyName("示例科技有限公司");
        form.setSlogan("专注行业数字化解决方案");
        form.setSiteUrl("http://localhost:8086");
        form.setCopyrightStartYear(2014);
        form.setCopyrightEndYear(Year.now().getValue());
        form.setIcpNumber("京ICP备00000000号");
        form.setIcpLink("https://beian.miit.gov.cn/");
        form.setContactPhone("400-000-0000");
        form.setContactEmail("contact@example.com");
        form.setContactAddress("北京市朝阳区示例路 100 号");
        form.setDefaultSeoTitle("示例科技有限公司 - 企业官网");
        form.setDefaultSeoDescription("示例科技有限公司官方网站，提供产品介绍、解决方案与企业资讯。");
        form.setDefaultSeoKeywords("示例科技,企业官网,数字化,解决方案");
        siteSettingsService.save(form);
    }

    private void seedMenus() {
        CmsMenu header = new CmsMenu();
        header.setCode("header");
        header.setName("顶部导航");
        header.setStatus(BaseObj.ENABLED);
        header = menuRepository.save(header);

        CmsMenu footer = new CmsMenu();
        footer.setCode("footer");
        footer.setName("页脚导航");
        footer.setStatus(BaseObj.ENABLED);
        footer = menuRepository.save(footer);

        saveMenuItem(header.getId(), "首页", portalPaths.path("/"), 0);
        saveMenuItem(header.getId(), "关于我们", portalPaths.path("/about"), 1);
        saveMenuItem(header.getId(), "资讯中心", portalPaths.path("/articles"), 2);
        saveMenuItem(header.getId(), "常见问题", portalPaths.path("/faq"), 3);
        saveMenuItem(header.getId(), "友情链接", portalPaths.path("/links"), 4);
        saveMenuItem(header.getId(), "联系我们", portalPaths.path("/contact"), 5);

        saveMenuItem(footer.getId(), "关于我们", portalPaths.path("/about"), 0);
        saveMenuItem(footer.getId(), "网站地图", portalPaths.path("/sitemap"), 1);
        saveMenuItem(footer.getId(), "管理后台", "/console/login", 2);
    }

    private void saveMenuItem(java.util.UUID menuId, String title, String url, int sort) {
        CmsMenuItem item = new CmsMenuItem();
        item.setMenuId(menuId);
        item.setTitle(title);
        item.setUrlType(CmsMenuItem.URL_TYPE_INTERNAL);
        item.setUrl(url);
        item.setTarget("_self");
        item.setSortOrder(sort);
        item.setVisible(true);
        item.setStatus(BaseObj.ENABLED);
        menuItemRepository.save(item);
    }

    private void seedPages() {
        saveSystemPage("about", "关于我们", """
                <h2>公司简介</h2>
                <p>示例科技有限公司成立于 2014 年，致力于为企业提供可靠的数字化产品与技术服务。</p>
                <h2>我们的优势</h2>
                <ul>
                <li>丰富的行业实践经验</li>
                <li>稳定可靠的技术架构</li>
                <li>完善的售后支持体系</li>
                </ul>
                """, 0);
        saveSystemPage("contact", "联系我们", """
                <p>欢迎通过以下方式与我们取得联系，我们将尽快回复您的咨询。</p>
                <p>您也可以直接拨打页面顶部电话，或发送邮件至联系邮箱。</p>
                """, 1);
    }

    private void saveSystemPage(String slug, String title, String content, int sort) {
        if (pageRepository.findBySlugAndStatusNot(slug, BaseObj.DELETED).isPresent()) {
            return;
        }
        CmsPage page = new CmsPage();
        page.setSlug(slug);
        page.setTitle(title);
        page.setContent(content);
        page.setPageType(CmsPage.TYPE_SYSTEM);
        page.setSortOrder(sort);
        page.setStatus(BaseObj.ENABLED);
        pageRepository.save(page);
    }

    private void seedArticles() {
        saveArticle("welcome-2025", "欢迎访问示例科技官网",
                "示例科技全新官网上线，为您提供更好的产品与服务体验。",
                """
                <p>示例科技有限公司官方网站已全面升级，欢迎浏览我们的解决方案与最新资讯。</p>
                <p>如需商务合作，请通过「联系我们」页面与我们取得联系。</p>
                """,
                CmsArticle.CATEGORY_NEWS, 0);
        saveArticle("service-upgrade-notice", "系统维护公告",
                "为提升服务稳定性，我们将于近期进行系统维护。",
                """
                <p>维护期间部分在线服务可能短暂不可用，敬请谅解。</p>
                <p>如有紧急问题，请拨打客服热线 400-000-0000。</p>
                """,
                CmsArticle.CATEGORY_NOTICE, 1);
    }

    private void saveArticle(String slug, String title, String summary, String content, String category, int sort) {
        if (articleRepository.findBySlugAndStatusNot(slug, BaseObj.DELETED).isPresent()) {
            return;
        }
        CmsArticle article = new CmsArticle();
        article.setSlug(slug);
        article.setTitle(title);
        article.setSummary(summary);
        article.setContent(content);
        article.setCategory(category);
        article.setPublishedAt(LocalDateTime.now().minusDays(sort));
        article.setSortOrder(sort);
        article.setStatus(BaseObj.ENABLED);
        articleRepository.save(article);
    }

    private void seedBanners() {
        saveBanner("示例科技 · 数字化解决方案",
                "https://images.unsplash.com/photo-1497366216548-37526070297c?w=1200&h=400&fit=crop",
                portalPaths.path("/about"), 0);
        saveBanner("了解我们的服务",
                "https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?w=1200&h=400&fit=crop",
                portalPaths.path("/articles"), 1);
    }

    private void saveBanner(String title, String imageUrl, String linkUrl, int sort) {
        CmsBanner banner = new CmsBanner();
        banner.setTitle(title);
        banner.setImageUrl(imageUrl);
        banner.setLinkUrl(linkUrl);
        banner.setLinkTarget("_self");
        banner.setPosition(CmsBanner.POSITION_HOME);
        banner.setSortOrder(sort);
        banner.setStatus(BaseObj.ENABLED);
        bannerRepository.save(banner);
    }

    private void seedFaqs() {
        saveFaq("如何联系贵司？", "您可通过「联系我们」页面查看电话、邮箱与地址，或直接拨打 400 热线。", "通用", 0);
        saveFaq("是否提供定制开发？", "是的，我们可根据您的业务需求提供定制化解决方案，欢迎来电咨询。", "业务", 1);
        saveFaq("售后服务如何保障？", "我们提供标准质保与运维支持，具体条款以合同约定为准。", "服务", 2);
    }

    private void saveFaq(String q, String a, String category, int sort) {
        CmsFaq faq = new CmsFaq();
        faq.setQuestion(q);
        faq.setAnswer(a);
        faq.setCategory(category);
        faq.setSortOrder(sort);
        faq.setStatus(BaseObj.ENABLED);
        faqRepository.save(faq);
    }

    private void seedLinks() {
        saveLink("Spring 官方", "https://spring.io/", 0);
        saveLink("Thymeleaf", "https://www.thymeleaf.org/", 1);
    }

    private void saveLink(String name, String url, int sort) {
        CmsLink link = new CmsLink();
        link.setName(name);
        link.setUrl(url);
        link.setSortOrder(sort);
        link.setStatus(BaseObj.ENABLED);
        linkRepository.save(link);
    }
}
