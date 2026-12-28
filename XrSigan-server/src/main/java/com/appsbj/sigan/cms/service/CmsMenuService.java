package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.cms.dto.CmsMenuItemFormRequest;
import com.appsbj.sigan.cms.dto.CmsMenuItemOption;
import com.appsbj.sigan.cms.dto.CmsMenuItemOrderEntry;
import com.appsbj.sigan.cms.dto.CmsMenuItemView;
import com.appsbj.sigan.cms.entity.CmsMenu;
import com.appsbj.sigan.cms.entity.CmsMenuItem;

import java.util.List;
import java.util.UUID;

public interface CmsMenuService {

    List<CmsMenu> listMenus();

    CmsMenu getByCode(String code);

    List<CmsMenuItem> listItems(UUID menuId);

    List<CmsMenuItemView> buildMenuTree(String menuCode);

    List<CmsMenuItemView> buildAdminMenuTree(UUID menuId);

    List<CmsMenuItemOption> listParentOptions(UUID menuId, UUID excludeItemId);

    CmsMenuItem createItem(UUID menuId, CmsMenuItemFormRequest request);

    CmsMenuItem updateItem(UUID itemId, CmsMenuItemFormRequest request);

    void deleteItem(UUID itemId);

    void reorderItems(UUID menuId, List<CmsMenuItemOrderEntry> entries);
}
