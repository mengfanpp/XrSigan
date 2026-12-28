package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsMenuItemFormRequest;
import com.appsbj.starter.cms.dto.CmsMenuItemOption;
import com.appsbj.starter.cms.dto.CmsMenuItemReorderRequest;
import com.appsbj.starter.cms.entity.CmsMenu;
import com.appsbj.starter.cms.entity.CmsMenuItem;
import com.appsbj.starter.cms.service.CmsMenuService;
import com.appsbj.starter.controller.api.admin.AdminApiSupport;
import com.appsbj.starter.user.service.PermissionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@ConditionalOnCmsEnabled
@RestController
@RequestMapping("/api/v1/admin/cms/menus")
public class AdminCmsMenuController {

    @Autowired private CmsMenuService menuService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listMenus() {
        AdminApiSupport.require(permissionService, "cms-menus", "list");
        List<Map<String, Object>> rows = menuService.listMenus().stream()
                .map(this::toMenuDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", rows));
    }

    @GetMapping("/{menuId}/items")
    public ResponseEntity<ApiResponse<Map<String, Object>>> items(@PathVariable UUID menuId) {
        AdminApiSupport.require(permissionService, "cms-menus", "list");
        CmsMenu menu = findMenu(menuId);
        if (menu == null) {
            return ResponseEntity.ok(ApiResponse.error("菜单不存在"));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("menu", toMenuDto(menu));
        data.put("tree", menuService.buildAdminMenuTree(menuId));
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @GetMapping("/{menuId}/parent-options")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> parentOptions(
            @PathVariable UUID menuId,
            @RequestParam(required = false) UUID excludeItemId) {
        AdminApiSupport.require(permissionService, "cms-menus", "list");
        List<Map<String, Object>> options = menuService.listParentOptions(menuId, excludeItemId).stream()
                .map(this::toOptionDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", options));
    }

    @PostMapping("/{menuId}/items")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createItem(
            @PathVariable UUID menuId,
            @Valid @RequestBody CmsMenuItemFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-menus", "create");
        try {
            return ResponseEntity.ok(ApiResponse.success(
                    "创建成功", toItemDto(menuService.createItem(menuId, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{menuId}/items/reorder")
    public ResponseEntity<ApiResponse<Void>> reorder(
            @PathVariable UUID menuId,
            @RequestBody CmsMenuItemReorderRequest request) {
        AdminApiSupport.require(permissionService, "cms-menus", "update");
        try {
            menuService.reorderItems(menuId, request != null ? request.getItems() : null);
            return ResponseEntity.ok(ApiResponse.success("排序已保存", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/item/{itemId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> itemDetail(@PathVariable UUID itemId) {
        AdminApiSupport.require(permissionService, "cms-menus", "read");
        CmsMenuItem item = findItem(itemId);
        if (item == null) {
            return ResponseEntity.ok(ApiResponse.error("菜单项不存在"));
        }
        return ResponseEntity.ok(ApiResponse.success("获取成功", toItemDto(item)));
    }

    @PutMapping("/item/{itemId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateItem(
            @PathVariable UUID itemId,
            @Valid @RequestBody CmsMenuItemFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-menus", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success(
                    "更新成功", toItemDto(menuService.updateItem(itemId, request))));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/item/{itemId}")
    public ResponseEntity<ApiResponse<Void>> deleteItem(@PathVariable UUID itemId) {
        AdminApiSupport.require(permissionService, "cms-menus", "delete");
        try {
            menuService.deleteItem(itemId);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private CmsMenu findMenu(UUID menuId) {
        return menuService.listMenus().stream()
                .filter(m -> m.getId().equals(menuId))
                .findFirst()
                .orElse(null);
    }

    private CmsMenuItem findItem(UUID itemId) {
        return menuService.listMenus().stream()
                .flatMap(m -> menuService.listItems(m.getId()).stream())
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElse(null);
    }

    private Map<String, Object> toMenuDto(CmsMenu m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("code", m.getCode());
        map.put("name", m.getName());
        map.put("description", m.getDescription());
        return map;
    }

    private Map<String, Object> toItemDto(CmsMenuItem e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("menuId", e.getMenuId());
        m.put("parentId", e.getParentId());
        m.put("title", e.getTitle());
        m.put("urlType", e.getUrlType());
        m.put("url", e.getUrl());
        m.put("target", e.getTarget());
        m.put("sortOrder", e.getSortOrder());
        m.put("visible", e.getVisible());
        return m;
    }

    private Map<String, Object> toOptionDto(CmsMenuItemOption o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("label", o.getLabel());
        m.put("depth", o.getDepth());
        return m;
    }
}
