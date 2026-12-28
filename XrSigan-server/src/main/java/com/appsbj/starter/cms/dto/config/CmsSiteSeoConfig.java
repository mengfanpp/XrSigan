package com.appsbj.starter.cms.dto.config;

public class CmsSiteSeoConfig {

    private String defaultSeoTitle;
    private String defaultSeoDescription;
    private String defaultSeoKeywords;
    private String defaultOgImage;
    private String analyticsCode;
    private String googleAnalyticsId;
    private String baiduSiteVerification;
    private String so360SiteVerification;
    private String seoAuthor;
    private String defaultRobots = "index, follow";
    private String contentLanguage = "zh";

    public String getDefaultSeoTitle() { return defaultSeoTitle; }
    public void setDefaultSeoTitle(String defaultSeoTitle) { this.defaultSeoTitle = defaultSeoTitle; }
    public String getDefaultSeoDescription() { return defaultSeoDescription; }
    public void setDefaultSeoDescription(String defaultSeoDescription) { this.defaultSeoDescription = defaultSeoDescription; }
    public String getDefaultSeoKeywords() { return defaultSeoKeywords; }
    public void setDefaultSeoKeywords(String defaultSeoKeywords) { this.defaultSeoKeywords = defaultSeoKeywords; }
    public String getDefaultOgImage() { return defaultOgImage; }
    public void setDefaultOgImage(String defaultOgImage) { this.defaultOgImage = defaultOgImage; }
    public String getAnalyticsCode() { return analyticsCode; }
    public void setAnalyticsCode(String analyticsCode) { this.analyticsCode = analyticsCode; }
    public String getGoogleAnalyticsId() { return googleAnalyticsId; }
    public void setGoogleAnalyticsId(String googleAnalyticsId) { this.googleAnalyticsId = googleAnalyticsId; }
    public String getBaiduSiteVerification() { return baiduSiteVerification; }
    public void setBaiduSiteVerification(String baiduSiteVerification) { this.baiduSiteVerification = baiduSiteVerification; }
    public String getSo360SiteVerification() { return so360SiteVerification; }
    public void setSo360SiteVerification(String so360SiteVerification) { this.so360SiteVerification = so360SiteVerification; }
    public String getSeoAuthor() { return seoAuthor; }
    public void setSeoAuthor(String seoAuthor) { this.seoAuthor = seoAuthor; }
    public String getDefaultRobots() { return defaultRobots; }
    public void setDefaultRobots(String defaultRobots) { this.defaultRobots = defaultRobots; }
    public String getContentLanguage() { return contentLanguage; }
    public void setContentLanguage(String contentLanguage) { this.contentLanguage = contentLanguage; }
}
