package com.appsbj.starter.cms.dto;

import java.util.UUID;

/** 父级菜单下拉选项（带层级缩进展示） */
public class CmsMenuItemOption {

    private UUID id;
    private String label;
    private int depth;

    public CmsMenuItemOption() {}

    public CmsMenuItemOption(UUID id, String label, int depth) {
        this.id = id;
        this.label = label;
        this.depth = depth;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public int getDepth() { return depth; }
    public void setDepth(int depth) { this.depth = depth; }
}
