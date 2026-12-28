package com.appsbj.starter.cms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CmsMenuItemFormRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100)
    private String title;

    @NotBlank(message = "链接类型不能为空")
    private String urlType = "internal";

    @NotBlank(message = "链接地址不能为空")
    @Size(max = 500)
    private String url;

    private String target = "_self";
    private Integer sortOrder = 0;
    private Boolean visible = true;
    private String parentId;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getUrlType() { return urlType; }
    public void setUrlType(String urlType) { this.urlType = urlType; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getVisible() { return visible; }
    public void setVisible(Boolean visible) { this.visible = visible; }
    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }
}
