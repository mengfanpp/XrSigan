package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.config.PermissionConfig;
import com.appsbj.starter.dto.admin.AdminRoleDto;
import com.appsbj.starter.dto.admin.AdminRoleFormRequest;
import com.appsbj.starter.user.entity.Permission;
import com.appsbj.starter.user.entity.Role;
import com.appsbj.starter.user.entity.RoleConstants;
import com.appsbj.starter.user.repository.PermissionRepository;
import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.user.service.RoleService;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/roles")
public class AdminRoleController {

    private static final Logger logger = LoggerFactory.getLogger(AdminRoleController.class);

    @Autowired private RoleService roleService;
    @Autowired private PermissionRepository permissionRepository;
    @Autowired private PermissionService permissionService;
    @Autowired private PermissionConfig permissionConfig;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Page<AdminRoleDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        AdminApiSupport.require(permissionService, "roles", "list");
        Page<Role> roles = (keyword != null && !keyword.isBlank())
                ? roleService.findByNameContaining(keyword.trim(), PageRequest.of(page, size))
                : roleService.findAll(PageRequest.of(page, size));
        roles.forEach(r -> Hibernate.initialize(r.getPermissions()));
        return ResponseEntity.ok(ApiResponse.success("获取成功", roles.map(this::toDto)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<AdminRoleDto>> detail(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "roles", "read");
        Role role = roleService.findById(UUID.fromString(id));
        if (role == null) {
            return ResponseEntity.ok(ApiResponse.error("角色不存在"));
        }
        Hibernate.initialize(role.getPermissions());
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDto(role)));
    }

    @GetMapping("/meta")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "roles", "list");
        List<Permission> all = permissionRepository.findByStatusNot(-1);
        Map<String, List<Map<String, Object>>> grouped = all.stream()
                .sorted(Comparator.comparing(Permission::getName))
                .collect(Collectors.groupingBy(
                        Permission::getResource,
                        LinkedHashMap::new,
                        Collectors.mapping(p -> {
                            Map<String, Object> item = new LinkedHashMap<>();
                            item.put("id", p.getId().toString());
                            item.put("name", p.getName());
                            item.put("description", p.getDescription());
                            item.put("action", p.getAction());
                            return item;
                        }, Collectors.toList())));
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("groupedPermissions", grouped);
        meta.put("resourceNames", permissionConfig.getResourceDisplayNames());
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<AdminRoleDto>> create(@RequestBody AdminRoleFormRequest form) {
        AdminApiSupport.require(permissionService, "roles", "create");
        try {
            Role role = saveRole(form, true);
            Hibernate.initialize(role.getPermissions());
            return ResponseEntity.ok(ApiResponse.success("角色创建成功", toDto(role)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("创建角色失败", e);
            return ResponseEntity.ok(ApiResponse.error("创建失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<AdminRoleDto>> update(
            @PathVariable String id, @RequestBody AdminRoleFormRequest form) {
        AdminApiSupport.require(permissionService, "roles", "update");
        try {
            form.setId(UUID.fromString(id));
            Role role = saveRole(form, false);
            Hibernate.initialize(role.getPermissions());
            return ResponseEntity.ok(ApiResponse.success("角色更新成功", toDto(role)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("更新角色失败", e);
            return ResponseEntity.ok(ApiResponse.error("更新失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "roles", "delete");
        try {
            Role role = roleService.findById(UUID.fromString(id));
            if (role == null) {
                return ResponseEntity.ok(ApiResponse.error("角色不存在"));
            }
            if (RoleConstants.ADMIN_CODE.equals(role.getCode())) {
                return ResponseEntity.ok(ApiResponse.error("系统管理员角色不允许删除"));
            }
            if (roleService.isUsedByUsers(id)) {
                return ResponseEntity.ok(ApiResponse.error("该角色正在被用户使用，无法删除"));
            }
            roleService.deleteById(UUID.fromString(id));
            return ResponseEntity.ok(ApiResponse.success("角色删除成功"));
        } catch (Exception e) {
            logger.error("删除角色失败", e);
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    private Role saveRole(AdminRoleFormRequest form, boolean creating) {
        if (form.getName() == null || form.getName().isBlank()) {
            throw new ValidationException("角色名称不能为空");
        }
        Role role;
        if (creating) {
            if (roleService.existsByName(form.getName().trim())) {
                throw new ValidationException("角色名称已存在，请使用其他名称");
            }
            role = new Role();
        } else {
            role = roleService.findById(form.getId());
            if (role == null) {
                throw new ValidationException("角色不存在");
            }
            if (RoleConstants.ADMIN_CODE.equals(role.getCode())) {
                throw new ValidationException("系统管理员角色不允许编辑");
            }
            if (!role.getName().equals(form.getName().trim()) && roleService.existsByName(form.getName().trim())) {
                throw new ValidationException("角色名称已存在，请使用其他名称");
            }
        }
        role.setName(form.getName().trim());
        role.setDescription(form.getDescription());
        role.setPermissions(resolvePermissions(form.getSelectedPermissionIds()));
        return roleService.save(role);
    }

    private Set<Permission> resolvePermissions(List<String> selectedPermissionIds) {
        Set<Permission> perms = new HashSet<>();
        if (selectedPermissionIds == null || selectedPermissionIds.isEmpty()) {
            return perms;
        }
        Set<UUID> ids = new HashSet<>();
        for (String pid : selectedPermissionIds) {
            ids.add(UUID.fromString(pid));
        }
        List<Permission> existing = permissionRepository.findAllByIdAndStatusNotDeleted(ids);
        if (existing.size() != ids.size()) {
            throw new ValidationException("存在无效或已删除的权限");
        }
        for (UUID id : ids) {
            perms.add(permissionRepository.getReferenceById(id));
        }
        return perms;
    }

    private AdminRoleDto toDto(Role role) {
        AdminRoleDto dto = new AdminRoleDto();
        dto.setId(role.getId());
        dto.setCode(role.getCode());
        dto.setName(role.getName());
        dto.setDescription(role.getDescription());
        dto.setAdminRole(RoleConstants.ADMIN_CODE.equals(role.getCode()));
        dto.setCreatedAt(role.getCreatedAt());
        dto.setUpdatedAt(role.getUpdatedAt());
        if (role.getPermissions() != null) {
            dto.setPermissionCount(role.getPermissions().size());
            dto.setPermissionIds(role.getPermissions().stream()
                    .map(p -> p.getId().toString())
                    .collect(Collectors.toList()));
        }
        return dto;
    }
}
