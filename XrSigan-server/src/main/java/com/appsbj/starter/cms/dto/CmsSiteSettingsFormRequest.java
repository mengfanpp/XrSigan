package com.appsbj.starter.cms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CmsSiteSettingsFormRequest {

    @NotBlank(message = "站点名称不能为空")
    @Size(max = 200)
    private String siteName;

    @Size(max = 500)
    private String siteUrl;

    @Size(max = 500)
    private String logoUrl;

    @Size(max = 500)
    private String slogan;

    @Size(max = 200)
    private String companyName;

    private Integer copyrightStartYear;
    private Integer copyrightEndYear;

    @Size(max = 100)
    private String icpNumber;

    @Size(max = 500)
    private String icpLink;

    @Size(max = 100)
    private String policeRecord;

    @Size(max = 500)
    private String policeLink;

    @Size(max = 50)
    private String contactPhone;

    @Size(max = 100)
    private String contactEmail;

    @Size(max = 500)
    private String contactAddress;

    @Size(max = 100)
    private String contactWechat;

    @Size(max = 1000)
    private String mapEmbedUrl;

    @Size(max = 200)
    private String defaultSeoTitle;

    @Size(max = 500)
    private String defaultSeoDescription;

    @Size(max = 500)
    private String defaultSeoKeywords;

    @Size(max = 500)
    private String defaultOgImage;

    @Size(max = 2000)
    private String analyticsCode;

    @Size(max = 50)
    private String googleAnalyticsId;

    @Size(max = 200)
    private String baiduSiteVerification;

    @Size(max = 200)
    private String so360SiteVerification;

    @Size(max = 200)
    private String seoAuthor;

    @Size(max = 100)
    private String defaultRobots;

    @Size(max = 20)
    private String contentLanguage;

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
}
