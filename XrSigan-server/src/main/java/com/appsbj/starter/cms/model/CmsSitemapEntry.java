package com.appsbj.starter.cms.model;

import java.time.LocalDate;

/**
 * XML 站点地图中的单个 URL 条目。
 */
public class CmsSitemapEntry {

    private String loc;
    private LocalDate lastmod;
    private String changefreq;
    private Double priority;

    public CmsSitemapEntry() {
    }

    public CmsSitemapEntry(String loc, LocalDate lastmod, String changefreq, Double priority) {
        this.loc = loc;
        this.lastmod = lastmod;
        this.changefreq = changefreq;
        this.priority = priority;
    }

    public String getLoc() {
        return loc;
    }

    public void setLoc(String loc) {
        this.loc = loc;
    }

    public LocalDate getLastmod() {
        return lastmod;
    }

    public void setLastmod(LocalDate lastmod) {
        this.lastmod = lastmod;
    }

    public String getChangefreq() {
        return changefreq;
    }

    public void setChangefreq(String changefreq) {
        this.changefreq = changefreq;
    }

    public Double getPriority() {
        return priority;
    }

    public void setPriority(Double priority) {
        this.priority = priority;
    }
}
