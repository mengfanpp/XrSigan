package com.appsbj.starter.cms.dto;

import java.util.ArrayList;
import java.util.List;

public class CmsMenuItemReorderRequest {

    private List<CmsMenuItemOrderEntry> items = new ArrayList<>();

    public List<CmsMenuItemOrderEntry> getItems() { return items; }
    public void setItems(List<CmsMenuItemOrderEntry> items) { this.items = items; }
}
