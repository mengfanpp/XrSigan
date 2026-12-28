package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.dto.admin.AdminOrganizationDto;
import com.appsbj.starter.dto.admin.AdminOrganizationFormRequest;
import com.appsbj.starter.user.entity.Organization;
import com.appsbj.starter.user.service.OrganizationService;
import com.appsbj.starter.user.service.PermissionService;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/organizations")
public class AdminOrganizationController {

    private static final Logger logger = LoggerFactory.getLogger(AdminOrganizationController.class);

    @Autowired private OrganizationService organizationService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<AdminOrganizationDto>>> tree(
            @RequestParam(required = false) String keyword) {
        AdminApiSupport.require(permissionService, "organizations", "list");
        List<Organization> all = organizationService.findAllNotDeleted();
        all.forEach(o -> Hibernate.initialize(o.getParent()));
        List<Organization> roots = buildTree(all);
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            roots = filterTree(roots, kw);
        }
        return ResponseEntity.ok(ApiResponse.success("获取成功",
                roots.stream().map(this::toDtoDeep).collect(Collectors.toList())));
    }

    /**
     * 组织下拉选项（扁平 id/name）。供用户表单等业务筛选使用，
     * 不要求 organizations.list，具备任一相关业务权限即可。
     */
    @GetMapping("/options")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Map<String, String>>>> options() {
        AdminApiSupport.requireAny(
                permissionService,
                new String[]{"organizations", "list"},
                new String[]{"organizations", "create"},
                new String[]{"organizations", "update"},
                new String[]{"users", "list"},
                new String[]{"users", "create"},
                new String[]{"users", "update"},
                new String[]{"roles", "list"},
                new String[]{"roles", "update"});
        List<Organization> all = organizationService.findAllNotDeleted();
        List<Map<String, String>> options = all.stream()
                .sorted(Comparator
                        .comparing((Organization o) -> o.getSortOrder() != null ? o.getSortOrder() : 0)
                        .thenComparing(Organization::getName, Comparator.nullsLast(String::compareTo)))
                .map(o -> {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("id", o.getId().toString());
                    item.put("name", o.getName());
                    return item;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", options));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<AdminOrganizationDto>> detail(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "organizations", "read");
        Organization org = organizationService.findById(UUID.fromString(id));
        if (org == null) {
            return ResponseEntity.ok(ApiResponse.error("组织机构不存在"));
        }
        Hibernate.initialize(org.getParent());
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDtoFlat(org)));
    }

    @GetMapping("/meta")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta(
            @RequestParam(required = false) String excludeId) {
        AdminApiSupport.require(permissionService, "organizations", "list");
        List<Organization> all = organizationService.findAllNotDeleted();
        all.forEach(o -> Hibernate.initialize(o.getParent()));
        Set<UUID> exclude = new HashSet<>();
        if (excludeId != null && !excludeId.isBlank()) {
            UUID self = UUID.fromString(excludeId);
            exclude.add(self);
            collectChildrenIds(self, exclude, all);
        }
        List<Organization> eligible = all.stream()
                .filter(o -> !exclude.contains(o.getId()))
                .collect(Collectors.toList());

        List<Map<String, Object>> options = eligible.stream()
                .sorted(Comparator
                        .comparing((Organization o) -> o.getSortOrder() != null ? o.getSortOrder() : 0)
                        .thenComparing(Organization::getName))
                .map(o -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", o.getId().toString());
                    item.put("name", o.getName());
                    item.put("label", o.getName());
                    return item;
                }).collect(Collectors.toList());

        List<Map<String, Object>> parentTree = buildParentTreeOptions(eligible);

        List<Map<String, String>> types = Arrays.stream(Organization.OrgType.values())
                .map(t -> {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("value", t.name());
                    item.put("label", t.getDisplayName());
                    return item;
                }).collect(Collectors.toList());

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("parentOptions", options);
        meta.put("parentTree", parentTree);
        meta.put("orgTypes", types);
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<AdminOrganizationDto>> create(
            @RequestBody AdminOrganizationFormRequest form) {
        AdminApiSupport.require(permissionService, "organizations", "create");
        try {
            Organization saved = saveOrg(form, true);
            Hibernate.initialize(saved.getParent());
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDtoFlat(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("创建组织失败", e);
            return ResponseEntity.ok(ApiResponse.error("创建失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<AdminOrganizationDto>> update(
            @PathVariable String id, @RequestBody AdminOrganizationFormRequest form) {
        AdminApiSupport.require(permissionService, "organizations", "update");
        try {
            form.setId(UUID.fromString(id));
            Organization saved = saveOrg(form, false);
            Hibernate.initialize(saved.getParent());
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDtoFlat(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("更新组织失败", e);
            return ResponseEntity.ok(ApiResponse.error("更新失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "organizations", "delete");
        try {
            UUID uuid = UUID.fromString(id);
            Organization org = organizationService.findById(uuid);
            if (org == null) {
                return ResponseEntity.ok(ApiResponse.error("组织机构不存在"));
            }
            List<Organization> children = organizationService.findByParentId(uuid);
            if (children != null && !children.isEmpty()) {
                return ResponseEntity.ok(ApiResponse.error("该组织机构下存在子组织，无法删除"));
            }
            organizationService.deleteById(uuid);
            return ResponseEntity.ok(ApiResponse.success("删除成功"));
        } catch (Exception e) {
            logger.error("删除组织失败", e);
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    private Organization saveOrg(AdminOrganizationFormRequest form, boolean creating) {
        if (form.getName() == null || form.getName().isBlank()) {
            throw new ValidationException("组织名称不能为空");
        }
        Organization org;
        if (creating) {
            if (organizationService.existsByName(form.getName().trim())) {
                throw new ValidationException("组织名称已存在");
            }
            org = new Organization();
        } else {
            org = organizationService.findById(form.getId());
            if (org == null) {
                throw new ValidationException("组织机构不存在");
            }
            if (!org.getName().equals(form.getName().trim())
                    && organizationService.existsByNameAndIdNot(form.getName().trim(), form.getId().toString())) {
                throw new ValidationException("组织名称已存在");
            }
        }

        String orgCode = form.getOrgCode() != null ? form.getOrgCode().trim() : null;
        if (orgCode != null && !orgCode.isEmpty()) {
            Organization byCode = organizationService.findByOrgCode(orgCode);
            if (byCode != null && (creating || !byCode.getId().equals(form.getId()))) {
                throw new ValidationException("组织编码已存在");
            }
        }

        org.setName(form.getName().trim());
        org.setOrgCode(orgCode != null && orgCode.isEmpty() ? null : orgCode);
        try {
            org.setOrgType(Organization.OrgType.valueOf(
                    form.getOrgType() != null ? form.getOrgType() : "DEPARTMENT"));
        } catch (Exception e) {
            throw new ValidationException("无效的组织类型");
        }
        org.setManager(form.getManager());
        org.setPhone(form.getPhone());
        org.setEmail(form.getEmail());
        org.setAddress(form.getAddress());
        org.setSortOrder(form.getSortOrder() != null ? form.getSortOrder() : 0);
        org.setRemarks(form.getRemarks());

        if (form.getParentId() != null) {
            if (!creating && form.getId().equals(form.getParentId())) {
                throw new ValidationException("不能将自己设置为上级组织");
            }
            Organization parent = organizationService.findById(form.getParentId());
            if (parent == null) {
                throw new ValidationException("上级组织不存在");
            }
            if (!creating) {
                List<UUID> exclude = new ArrayList<>();
                exclude.add(form.getId());
                collectChildrenIds(form.getId(), exclude, organizationService.findAllNotDeleted());
                if (exclude.contains(form.getParentId())) {
                    throw new ValidationException("不能将子组织设置为上级组织，会造成循环引用");
                }
            }
            org.setParent(parent);
        } else {
            org.setParent(null);
        }
        return organizationService.save(org);
    }

    private List<Organization> buildTree(List<Organization> all) {
        Map<UUID, Organization> map = new HashMap<>();
        Map<UUID, List<Organization>> children = new HashMap<>();
        for (Organization o : all) {
            map.put(o.getId(), o);
            children.put(o.getId(), new ArrayList<>());
            o.setChildren(new ArrayList<>());
        }
        List<Organization> roots = new ArrayList<>();
        for (Organization o : all) {
            if (o.getParent() == null) {
                roots.add(o);
            } else {
                UUID pid = o.getParent().getId();
                if (children.containsKey(pid)) {
                    children.get(pid).add(o);
                } else {
                    roots.add(o);
                }
            }
        }
        for (Organization root : roots) {
            attachChildren(root, children);
        }
        sortOrgs(roots);
        return roots;
    }

    private void attachChildren(Organization org, Map<UUID, List<Organization>> childrenMap) {
        List<Organization> kids = childrenMap.getOrDefault(org.getId(), List.of());
        sortOrgs(kids);
        org.setChildren(kids);
        for (Organization kid : kids) {
            attachChildren(kid, childrenMap);
        }
    }

    private void sortOrgs(List<Organization> list) {
        list.sort(Comparator
                .comparing((Organization o) -> o.getSortOrder() != null ? o.getSortOrder() : 0)
                .thenComparing(Organization::getName));
    }

    private List<Organization> filterTree(List<Organization> roots, String kw) {
        List<Organization> result = new ArrayList<>();
        for (Organization root : roots) {
            Organization filtered = filterNode(root, kw);
            if (filtered != null) {
                result.add(filtered);
            }
        }
        return result;
    }

    private Organization filterNode(Organization node, String kw) {
        List<Organization> matchedChildren = new ArrayList<>();
        if (node.getChildren() != null) {
            for (Organization child : node.getChildren()) {
                Organization filtered = filterNode(child, kw);
                if (filtered != null) {
                    matchedChildren.add(filtered);
                }
            }
        }
        boolean selfMatch = (node.getName() != null && node.getName().toLowerCase().contains(kw))
                || (node.getOrgCode() != null && node.getOrgCode().toLowerCase().contains(kw));
        if (selfMatch || !matchedChildren.isEmpty()) {
            node.setChildren(matchedChildren);
            return node;
        }
        return null;
    }

    private List<Map<String, Object>> buildParentTreeOptions(List<Organization> eligible) {
        Set<UUID> ids = eligible.stream().map(Organization::getId).collect(Collectors.toSet());
        Map<UUID, List<Organization>> children = new HashMap<>();
        for (Organization o : eligible) {
            children.put(o.getId(), new ArrayList<>());
        }
        List<Organization> roots = new ArrayList<>();
        for (Organization o : eligible) {
            if (o.getParent() == null || !ids.contains(o.getParent().getId())) {
                roots.add(o);
            } else {
                children.get(o.getParent().getId()).add(o);
            }
        }
        sortOrgs(roots);
        return roots.stream().map(o -> toTreeOption(o, children)).collect(Collectors.toList());
    }

    private Map<String, Object> toTreeOption(Organization org, Map<UUID, List<Organization>> childrenMap) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("key", org.getId().toString());
        node.put("label", org.getName());
        List<Organization> kids = childrenMap.getOrDefault(org.getId(), List.of());
        sortOrgs(kids);
        if (!kids.isEmpty()) {
            node.put("children", kids.stream()
                    .map(k -> toTreeOption(k, childrenMap))
                    .collect(Collectors.toList()));
        }
        return node;
    }

    private void collectChildrenIds(UUID parentId, Collection<UUID> target, List<Organization> all) {
        for (Organization o : all) {
            if (o.getParent() != null && parentId.equals(o.getParent().getId())) {
                if (target.add(o.getId())) {
                    collectChildrenIds(o.getId(), target, all);
                }
            }
        }
    }

    private AdminOrganizationDto toDtoDeep(Organization org) {
        AdminOrganizationDto dto = toDtoFlat(org);
        if (org.getChildren() != null) {
            dto.setChildren(org.getChildren().stream().map(this::toDtoDeep).collect(Collectors.toList()));
        }
        return dto;
    }

    private AdminOrganizationDto toDtoFlat(Organization org) {
        AdminOrganizationDto dto = new AdminOrganizationDto();
        dto.setId(org.getId());
        dto.setName(org.getName());
        dto.setOrgCode(org.getOrgCode());
        if (org.getOrgType() != null) {
            dto.setOrgType(org.getOrgType().name());
            dto.setOrgTypeLabel(org.getOrgType().getDisplayName());
        }
        if (org.getParent() != null) {
            dto.setParentId(org.getParent().getId());
            dto.setParentName(org.getParent().getName());
        }
        dto.setManager(org.getManager());
        dto.setPhone(org.getPhone());
        dto.setEmail(org.getEmail());
        dto.setAddress(org.getAddress());
        dto.setSortOrder(org.getSortOrder());
        dto.setRemarks(org.getRemarks());
        return dto;
    }
}
