package com.appsbj.starter.cms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CmsBannerFormRequest {

    @Size(max = 200)
    private String title;

    @NotBlank(message = "图片 URL 不能为空")
    @Size(max = 500)
    private String imageUrl;

    @Size(max = 500)
    private String linkUrl;

    @Size(max = 20)
    private String linkTarget = "_self";

    @NotBlank(message = "展示位置不能为空")
    @Size(max = 50)
    private String position = "home";

    private Integer sortOrder = 0;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }
    public String getLinkTarget() { return linkTarget; }
    public void setLinkTarget(String linkTarget) { this.linkTarget = linkTarget; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
