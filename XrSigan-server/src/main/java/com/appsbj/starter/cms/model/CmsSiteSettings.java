package com.appsbj.starter.cms.model;

import java.time.Year;

/**
 * CMS 站点设置聚合视图（从 system_configs 多条 JSON 合并，非持久化实体）。
 */
public class CmsSiteSettings {

    private String siteName = "示例企业";
    private String siteUrl;
    private String logoUrl;
    private String slogan;
    private String companyName;

    private Integer copyrightStartYear = 2014;
    private Integer copyrightEndYear;
    private String icpNumber;
    private String icpLink;
    private String policeRecord;
    private String policeLink;

    private String contactPhone;
    private String contactEmail;
    private String contactAddress;
    private String contactWechat;
    private String mapEmbedUrl;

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

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }
    public String getSiteUrl() { return siteUrl; }
    public void setSiteUrl(String siteUrl) { this.siteUrl = siteUrl; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getSlogan() { return slogan; }
    public void setSlogan(String slogan) { this.slogan = slogan; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public Integer getCopyrightStartYear() { return copyrightStartYear; }
    public void setCopyrightStartYear(Integer copyrightStartYear) { this.copyrightStartYear = copyrightStartYear; }
    public Integer getCopyrightEndYear() { return copyrightEndYear; }
    public void setCopyrightEndYear(Integer copyrightEndYear) { this.copyrightEndYear = copyrightEndYear; }
    public String getIcpNumber() { return icpNumber; }
    public void setIcpNumber(String icpNumber) { this.icpNumber = icpNumber; }
    public String getIcpLink() { return icpLink; }
    public void setIcpLink(String icpLink) { this.icpLink = icpLink; }
    public String getPoliceRecord() { return policeRecord; }
    public void setPoliceRecord(String policeRecord) { this.policeRecord = policeRecord; }
    public String getPoliceLink() { return policeLink; }
    public void setPoliceLink(String policeLink) { this.policeLink = policeLink; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
    public String getContactAddress() { return contactAddress; }
    public void setContactAddress(String contactAddress) { this.contactAddress = contactAddress; }
    public String getContactWechat() { return contactWechat; }
    public void setContactWechat(String contactWechat) { this.contactWechat = contactWechat; }
    public String getMapEmbedUrl() { return mapEmbedUrl; }
    public void setMapEmbedUrl(String mapEmbedUrl) { this.mapEmbedUrl = mapEmbedUrl; }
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

    /** 单页 noIndex 优先于站点默认 robots 指令 */
    public String resolveRobotsContent(boolean pageNoIndex) {
        if (pageNoIndex) {
            return "noindex,nofollow";
        }
        return defaultRobots != null && !defaultRobots.isBlank() ? defaultRobots.trim() : "index, follow";
    }

    public String resolveContentLanguage() {
        return contentLanguage != null && !contentLanguage.isBlank() ? contentLanguage.trim() : "zh";
    }

    public String buildCopyrightText() {
        String name = companyName != null && !companyName.isBlank() ? companyName : siteName;
        int start = copyrightStartYear != null ? copyrightStartYear : 2014;
        int end = copyrightEndYear != null ? copyrightEndYear : Year.now().getValue();
        String yearPart = start == end ? String.valueOf(start) : start + "-" + end;
        return "Copyright © " + name + " " + yearPart;
    }
}
