package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.dto.CmsMenuItemFormRequest;
import com.appsbj.starter.cms.dto.CmsMenuItemOption;
import com.appsbj.starter.cms.dto.CmsMenuItemOrderEntry;
import com.appsbj.starter.cms.dto.CmsMenuItemView;
import com.appsbj.starter.cms.entity.CmsMenu;
import com.appsbj.starter.cms.entity.CmsMenuItem;
import com.appsbj.starter.cms.repository.CmsMenuItemRepository;
import com.appsbj.starter.cms.repository.CmsMenuRepository;
import com.appsbj.starter.cms.service.CmsMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsMenuServiceImpl implements CmsMenuService {

    /** 最大层级：1=顶级，2=二级，3=三级 */
    private static final int MAX_DEPTH = 3;

    @Autowired
    private CmsMenuRepository menuRepository;

    @Autowired
    private CmsMenuItemRepository itemRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CmsMenu> listMenus() {
        return menuRepository.findAll().stream()
                .filter(m -> !BaseObj.DELETED.equals(m.getStatus()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CmsMenu getByCode(String code) {
        return menuRepository.findByCodeAndStatusNot(code, BaseObj.DELETED)
                .orElseThrow(() -> ValidationException.format("菜单不存在: " + code));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsMenuItem> listItems(UUID menuId) {
        return itemRepository.findByMenuId(menuId, BaseObj.DELETED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsMenuItemView> buildMenuTree(String menuCode) {
        CmsMenu menu = getByCode(menuCode);
        return buildTreeFromItems(itemRepository.findVisibleByMenuId(menu.getId(), BaseObj.DELETED));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsMenuItemView> buildAdminMenuTree(UUID menuId) {
        return buildTreeFromItems(itemRepository.findByMenuId(menuId, BaseObj.DELETED));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsMenuItemOption> listParentOptions(UUID menuId, UUID excludeItemId) {
        List<CmsMenuItemView> tree = buildAdminMenuTree(menuId);
        Set<UUID> excluded = new HashSet<>();
        if (excludeItemId != null) {
            excluded.add(excludeItemId);
            collectDescendantIds(tree, excludeItemId, excluded);
        }
        List<CmsMenuItemOption> options = new ArrayList<>();
        appendParentOptions(tree, 0, excluded, options);
        return options;
    }

    @Override
    @Transactional
    public CmsMenuItem createItem(UUID menuId, CmsMenuItemFormRequest request) {
        menuRepository.findById(menuId)
                .filter(m -> !BaseObj.DELETED.equals(m.getStatus()))
                .orElseThrow(() -> ValidationException.format("菜单不存在"));
        CmsMenuItem item = new CmsMenuItem();
        item.setMenuId(menuId);
        item.setStatus(BaseObj.ENABLED);
        applyForm(item, request, null);
        return itemRepository.save(item);
    }

    @Override
    @Transactional
    public CmsMenuItem updateItem(UUID itemId, CmsMenuItemFormRequest request) {
        CmsMenuItem item = findActiveItem(itemId);
        applyForm(item, request, itemId);
        return itemRepository.save(item);
    }

    @Override
    @Transactional
    public void deleteItem(UUID itemId) {
        CmsMenuItem item = findActiveItem(itemId);
        softDeleteWithDescendants(item.getMenuId(), itemId);
    }

    @Override
    @Transactional
    public void reorderItems(UUID menuId, List<CmsMenuItemOrderEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            throw ValidationException.format("排序数据不能为空");
        }
        menuRepository.findById(menuId)
                .filter(m -> !BaseObj.DELETED.equals(m.getStatus()))
                .orElseThrow(() -> ValidationException.format("菜单不存在"));

        List<CmsMenuItem> existing = itemRepository.findByMenuId(menuId, BaseObj.DELETED);
        if (entries.size() != existing.size()) {
            throw ValidationException.format("菜单项数量不匹配，请刷新页面后重试");
        }

        Map<UUID, CmsMenuItem> itemMap = new LinkedHashMap<>();
        for (CmsMenuItem item : existing) {
            itemMap.put(item.getId(), item);
        }

        Map<UUID, UUID> parentById = new LinkedHashMap<>();
        for (CmsMenuItemOrderEntry entry : entries) {
            if (entry.getId() == null) {
                throw ValidationException.format("菜单项 ID 无效");
            }
            if (!itemMap.containsKey(entry.getId())) {
                throw ValidationException.format("存在不属于当前菜单的菜单项");
            }
            parentById.put(entry.getId(), entry.getParentId());
        }

        for (CmsMenuItemOrderEntry entry : entries) {
            UUID parentId = entry.getParentId();
            if (parentId != null) {
                if (parentId.equals(entry.getId())) {
                    throw ValidationException.format("不能将菜单项设为自己的父级");
                }
                if (!itemMap.containsKey(parentId)) {
                    throw ValidationException.format("父级菜单项无效");
                }
                if (isDescendantInMap(parentById, entry.getId(), parentId)) {
                    throw ValidationException.format("不能将菜单项移动到其下级之下");
                }
            }
            int depth = resolveDepthFromMap(entry.getId(), parentById);
            if (depth >= MAX_DEPTH) {
                throw ValidationException.format("菜单最多支持 " + MAX_DEPTH + " 级");
            }
        }

        for (CmsMenuItemOrderEntry entry : entries) {
            CmsMenuItem item = itemMap.get(entry.getId());
            item.setParentId(entry.getParentId());
            item.setSortOrder(entry.getSortOrder() != null ? entry.getSortOrder() : 0);
            itemRepository.save(item);
        }
    }

    private static boolean isDescendantInMap(Map<UUID, UUID> parentById, UUID ancestorId, UUID nodeId) {
        UUID current = parentById.get(nodeId);
        while (current != null) {
            if (current.equals(ancestorId)) {
                return true;
            }
            current = parentById.get(current);
        }
        return false;
    }

    private static int resolveDepthFromMap(UUID itemId, Map<UUID, UUID> parentById) {
        int depth = 0;
        UUID current = parentById.get(itemId);
        while (current != null) {
            depth++;
            current = parentById.get(current);
        }
        return depth;
    }

    private void softDeleteWithDescendants(UUID menuId, UUID itemId) {
        List<CmsMenuItem> all = itemRepository.findByMenuId(menuId, BaseObj.DELETED);
        Set<UUID> toDelete = new HashSet<>();
        collectDescendants(all, itemId, toDelete);
        toDelete.add(itemId);
        for (CmsMenuItem candidate : all) {
            if (toDelete.contains(candidate.getId())) {
                candidate.setStatus(BaseObj.DELETED);
                itemRepository.save(candidate);
            }
        }
    }

    private static void collectDescendants(List<CmsMenuItem> all, UUID rootId, Set<UUID> target) {
        for (CmsMenuItem item : all) {
            if (rootId.equals(item.getParentId())) {
                target.add(item.getId());
                collectDescendants(all, item.getId(), target);
            }
        }
    }

    private CmsMenuItem findActiveItem(UUID itemId) {
        return itemRepository.findById(itemId)
                .filter(i -> !BaseObj.DELETED.equals(i.getStatus()))
                .orElseThrow(() -> ValidationException.format("菜单项不存在"));
    }

    private void applyForm(CmsMenuItem item, CmsMenuItemFormRequest request, UUID editingItemId) {
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        String url = request.getUrl() == null ? "" : request.getUrl().trim();
        if (title.isBlank()) {
            throw ValidationException.format("标题不能为空");
        }
        if (url.isBlank()) {
            throw ValidationException.format("链接地址不能为空");
        }

        UUID parentId = null;
        if (request.getParentId() != null && !request.getParentId().isBlank()) {
            parentId = UUID.fromString(request.getParentId().trim());
        }
        validateParent(item.getMenuId(), editingItemId, parentId);

        item.setTitle(title);
        item.setUrlType(request.getUrlType() != null ? request.getUrlType() : CmsMenuItem.URL_TYPE_INTERNAL);
        item.setUrl(url);
        item.setTarget(request.getTarget() != null ? request.getTarget() : "_self");
        item.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        item.setVisible(request.getVisible() != null ? request.getVisible() : true);
        item.setParentId(parentId);
    }

    private void validateParent(UUID menuId, UUID editingItemId, UUID parentId) {
        if (parentId == null) {
            return;
        }
        if (editingItemId != null && parentId.equals(editingItemId)) {
            throw ValidationException.format("不能将菜单项设为自己的父级");
        }
        CmsMenuItem parent = findActiveItem(parentId);
        if (!menuId.equals(parent.getMenuId())) {
            throw ValidationException.format("父级菜单项不属于当前菜单");
        }
        int parentDepth = resolveDepth(menuId, parentId);
        if (parentDepth + 1 >= MAX_DEPTH) {
            throw ValidationException.format("菜单最多支持 " + MAX_DEPTH + " 级，请选择更上层的父级");
        }
        if (editingItemId != null && isDescendant(menuId, editingItemId, parentId)) {
            throw ValidationException.format("不能将菜单项移动到其下级之下");
        }
    }

    private int resolveDepth(UUID menuId, UUID itemId) {
        List<CmsMenuItem> items = itemRepository.findByMenuId(menuId, BaseObj.DELETED);
        Map<UUID, UUID> parentMap = new LinkedHashMap<>();
        for (CmsMenuItem item : items) {
            parentMap.put(item.getId(), item.getParentId());
        }
        int depth = 0;
        UUID current = parentMap.get(itemId);
        while (current != null) {
            depth++;
            current = parentMap.get(current);
        }
        return depth;
    }

    private boolean isDescendant(UUID menuId, UUID ancestorId, UUID nodeId) {
        List<CmsMenuItem> items = itemRepository.findByMenuId(menuId, BaseObj.DELETED);
        Map<UUID, UUID> parentMap = new LinkedHashMap<>();
        for (CmsMenuItem item : items) {
            parentMap.put(item.getId(), item.getParentId());
        }
        UUID current = parentMap.get(nodeId);
        while (current != null) {
            if (current.equals(ancestorId)) {
                return true;
            }
            current = parentMap.get(current);
        }
        return false;
    }

    private static List<CmsMenuItemView> buildTreeFromItems(List<CmsMenuItem> items) {
        Map<UUID, CmsMenuItemView> map = new LinkedHashMap<>();
        List<CmsMenuItemView> roots = new ArrayList<>();

        for (CmsMenuItem item : items) {
            map.put(item.getId(), toView(item));
        }
        for (CmsMenuItem item : items) {
            CmsMenuItemView view = map.get(item.getId());
            if (item.getParentId() != null && map.containsKey(item.getParentId())) {
                map.get(item.getParentId()).getChildren().add(view);
            } else {
                roots.add(view);
            }
        }
        return roots;
    }

    private static void appendParentOptions(List<CmsMenuItemView> nodes, int depth,
                                            Set<UUID> excluded, List<CmsMenuItemOption> target) {
        for (CmsMenuItemView node : nodes) {
            if (!excluded.contains(node.getId()) && depth < MAX_DEPTH - 1) {
                target.add(new CmsMenuItemOption(node.getId(), indentLabel(node.getTitle(), depth), depth));
                appendParentOptions(node.getChildren(), depth + 1, excluded, target);
            }
        }
    }

    private static String indentLabel(String title, int depth) {
        if (depth <= 0) {
            return title;
        }
        return "　".repeat(depth) + "└ " + title;
    }

    private static void collectDescendantIds(List<CmsMenuItemView> nodes, UUID rootId, Set<UUID> target) {
        for (CmsMenuItemView node : nodes) {
            if (rootId.equals(node.getId())) {
                addAllIds(node, target);
                return;
            }
            collectDescendantIds(node.getChildren(), rootId, target);
        }
    }

    private static void addAllIds(CmsMenuItemView node, Set<UUID> target) {
        for (CmsMenuItemView child : node.getChildren()) {
            target.add(child.getId());
            addAllIds(child, target);
        }
    }

    private static CmsMenuItemView toView(CmsMenuItem item) {
        return new CmsMenuItemView(
                item.getId(),
                item.getParentId(),
                item.getTitle(),
                item.getUrlType(),
                item.getUrl(),
                item.getTarget(),
                item.getSortOrder(),
                item.getVisible());
    }
}
