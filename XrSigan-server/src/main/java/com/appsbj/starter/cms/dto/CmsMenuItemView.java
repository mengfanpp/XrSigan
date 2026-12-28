package com.appsbj.starter.cms.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CmsMenuItemView {

    private UUID id;
    private UUID parentId;
    private String title;
    private String urlType;
    private String url;
    private String target;
    private Integer sortOrder;
    private Boolean visible;
    private List<CmsMenuItemView> children = new ArrayList<>();

    public CmsMenuItemView() {}

    public CmsMenuItemView(UUID id, UUID parentId, String title, String urlType, String url, String target, Integer sortOrder, Boolean visible) {
        this.id = id;
        this.parentId = parentId;
        this.title = title;
        this.urlType = urlType;
        this.url = url;
        this.target = target;
        this.sortOrder = sortOrder;
        this.visible = visible;
    }

    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getParentId() { return parentId; }
    public void setParentId(UUID parentId) { this.parentId = parentId; }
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
    public List<CmsMenuItemView> getChildren() { return children; }
    public void setChildren(List<CmsMenuItemView> children) { this.children = children; }
}
