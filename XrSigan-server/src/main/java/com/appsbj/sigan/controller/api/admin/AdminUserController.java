package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.entity.BaseObj;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.dto.UserFormDto;
import com.appsbj.sigan.dto.admin.AdminUserDto;
import com.appsbj.sigan.service.PasswordPolicyService;
import com.appsbj.sigan.user.entity.Organization;
import com.appsbj.sigan.user.entity.Role;
import com.appsbj.sigan.user.entity.RoleConstants;
import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.service.OrganizationService;
import com.appsbj.sigan.user.service.PermissionService;
import com.appsbj.sigan.user.service.RoleService;
import com.appsbj.sigan.user.service.UserService;
import com.appsbj.sigan.user.validation.GenderValues;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理端用户 API
 */
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private static final Logger logger = LoggerFactory.getLogger(AdminUserController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    @Autowired(required = false)
    private OrganizationService organizationService;

    @Autowired
    private PasswordPolicyService passwordPolicyService;

    @Autowired
    private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminUserDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer status) {
        AdminApiSupport.require(permissionService, "users", "list");
        Pageable pageable = PageRequest.of(page, size);
        Page<User> users = userService.findUsers(keyword, department, status, pageable);
        userService.fillOrganizationNames(users.getContent());
        initializeRoles(users.getContent());
        return ResponseEntity.ok(ApiResponse.success("获取成功", users.map(this::toDto)));
    }

    /**
     * 用户下拉（id / username / realName / label）。
     * 不要求 users.list，具备用户管理或角色维护等权限即可。
     */
    @GetMapping("/options")
    public ResponseEntity<ApiResponse<List<Map<String, String>>>> options(
            @RequestParam(required = false) String keyword) {
        AdminApiSupport.requireAny(
                permissionService,
                new String[]{"users", "list"},
                new String[]{"users", "create"},
                new String[]{"users", "update"},
                new String[]{"roles", "list"},
                new String[]{"roles", "update"},
                new String[]{"organizations", "update"});
        Pageable pageable = PageRequest.of(0, 200);
        Page<User> users = userService.findUsers(keyword, null, BaseObj.ENABLED, pageable);
        List<Map<String, String>> options = users.getContent().stream()
                .map(u -> {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("id", u.getId().toString());
                    item.put("username", u.getUsername() == null ? "" : u.getUsername());
                    String realName = u.getRealName();
                    item.put("realName", realName == null ? "" : realName);
                    String label = (realName != null && !realName.isBlank())
                            ? realName + "（" + u.getUsername() + "）"
                            : u.getUsername();
                    item.put("label", label == null ? u.getId().toString() : label);
                    return item;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", options));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminUserDto>> detail(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "users", "read");
        User user = userService.findById(UUID.fromString(id));
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.error("用户不存在"));
        }
        userService.fillOrganizationNames(List.of(user));
        initializeRoles(List.of(user));
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDto(user)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminUserDto>> create(@Valid @RequestBody UserFormDto form) {
        AdminApiSupport.require(permissionService, "users", "create");
        try {
            User saved = saveUser(form, true);
            userService.fillOrganizationNames(List.of(saved));
            initializeRoles(List.of(saved));
            return ResponseEntity.ok(ApiResponse.success("用户创建成功", toDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("创建用户失败", e);
            return ResponseEntity.ok(ApiResponse.error("创建失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminUserDto>> update(
            @PathVariable String id, @Valid @RequestBody UserFormDto form) {
        AdminApiSupport.require(permissionService, "users", "update");
        try {
            form.setId(UUID.fromString(id));
            User saved = saveUser(form, false);
            userService.fillOrganizationNames(List.of(saved));
            initializeRoles(List.of(saved));
            return ResponseEntity.ok(ApiResponse.success("用户更新成功", toDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("更新用户失败", e);
            return ResponseEntity.ok(ApiResponse.error("更新失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "users", "delete");
        try {
            UUID userId = UUID.fromString(id);
            User user = userService.findById(userId);
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }
            if (user.isSuperAdmin()) {
                return ResponseEntity.ok(ApiResponse.error("超级管理员不允许删除"));
            }
            if ("admin".equals(user.getUsername())) {
                return ResponseEntity.ok(ApiResponse.error("不能删除管理员用户"));
            }
            userService.deleteById(userId);
            return ResponseEntity.ok(ApiResponse.success("用户删除成功"));
        } catch (Exception e) {
            logger.error("删除用户失败", e);
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Void>> updateStatus(
            @PathVariable String id, @RequestParam Integer status) {
        AdminApiSupport.require(permissionService, "users", "status");
        try {
            User user = userService.findById(UUID.fromString(id));
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }
            if (user.isSuperAdmin()) {
                return ResponseEntity.ok(ApiResponse.error("超级管理员不允许修改状态"));
            }
            userService.updateStatus(id, status);
            return ResponseEntity.ok(ApiResponse.success("状态更新成功"));
        } catch (Exception e) {
            logger.error("更新用户状态失败", e);
            return ResponseEntity.ok(ApiResponse.error("状态更新失败：" + e.getMessage()));
        }
    }

    @GetMapping("/meta")
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "users", "list");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("passwordHint", passwordPolicyService.getPasswordHint());
        meta.put("passwordMinLength", passwordPolicyService.getPasswordMinLength());

        boolean actorIsSuperAdmin = currentUserIsSuperAdmin();
        List<Map<String, Object>> roles = roleService.findAll().stream()
                .filter(role -> actorIsSuperAdmin || !RoleConstants.ADMIN_CODE.equals(role.getCode()))
                .map(role -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", role.getId().toString());
            item.put("name", role.getName());
            item.put("description", role.getDescription());
            return item;
        }).collect(Collectors.toList());
        meta.put("roles", roles);

        List<Map<String, Object>> orgOptions = new ArrayList<>();
        if (organizationService != null) {
            List<Organization> allOrgs = organizationService.findAllNotDeleted();
            if (allOrgs != null) {
                for (Organization org : flattenOrgTree(buildOrganizationTree(allOrgs), 0)) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", org.getId().toString());
                    item.put("name", org.getName());
                    item.put("label", buildOrgLabel(org));
                    orgOptions.add(item);
                }
            }
        }
        meta.put("organizations", orgOptions);
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @GetMapping("/check-username")
    public ResponseEntity<ApiResponse<Boolean>> checkUsername(
            @RequestParam String username, @RequestParam(required = false) String id) {
        AdminApiSupport.require(permissionService, "users", "list");
        boolean exists = (id != null && !id.isBlank())
                ? userService.existsByUsernameAndIdNot(username, id)
                : userService.existsByUsername(username);
        return ResponseEntity.ok(ApiResponse.success("检查完成", exists));
    }

    @GetMapping("/check-email")
    public ResponseEntity<ApiResponse<Boolean>> checkEmail(
            @RequestParam String email, @RequestParam(required = false) String id) {
        AdminApiSupport.require(permissionService, "users", "list");
        boolean exists = (id != null && !id.isBlank())
                ? userService.existsByEmailAndIdNot(email, id)
                : userService.existsByEmail(email);
        return ResponseEntity.ok(ApiResponse.success("检查完成", exists));
    }

    private User saveUser(UserFormDto form, boolean creating) {
        validateBusiness(form, creating);

        User user;
        if (creating) {
            user = new User();
            if (form.getPassword() == null || form.getPassword().isBlank()) {
                throw new ValidationException("密码不能为空");
            }
        } else {
            user = userService.findById(form.getId());
            if (user == null) {
                throw new ValidationException("用户不存在");
            }
            if (user.isSuperAdmin()) {
                throw new ValidationException("超级管理员不允许编辑");
            }
            initializeRoles(List.of(user));
        }

        user.setUsername(form.getUsername());
        user.setEmail(form.getEmail());
        user.setRealName(form.getRealName());
        user.setPhone(form.getPhone());
        user.setPosition(form.getPosition());
        GenderValues.applyToUser(user, form.getGender());
        user.setStatus(form.getStatus() != null ? form.getStatus() : BaseObj.ENABLED);
        setOrganizationCodes(user, form.getOrganizationId());

        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            String error = userService.updatePassword(user, form.getPassword(), true);
            if (error != null) {
                throw new ValidationException(error);
            }
        } else if (creating) {
            throw new ValidationException("密码不能为空");
        }

        updateUserRoles(user, form.getRoleIds(), creating);
        return userService.save(user);
    }

    private void validateBusiness(UserFormDto form, boolean creating) {
        int minLength = passwordPolicyService.getPasswordMinLength();
        String password = form.getPassword();
        if (creating) {
            if (password == null || password.isBlank()) {
                throw new ValidationException("密码不能为空");
            }
            if (password.length() < minLength) {
                throw new ValidationException(passwordPolicyService.getPasswordHint());
            }
            if (userService.existsByUsername(form.getUsername())) {
                throw new ValidationException("用户名已存在，请使用其他用户名");
            }
            if (userService.existsByEmail(form.getEmail())) {
                throw new ValidationException("邮箱已存在，请使用其他邮箱");
            }
        } else {
            if (password != null && !password.isBlank() && password.length() < minLength) {
                throw new ValidationException(passwordPolicyService.getPasswordHint());
            }
            if (userService.existsByUsernameAndIdNot(form.getUsername(), form.getId().toString())) {
                throw new ValidationException("用户名已存在，请使用其他用户名");
            }
            if (userService.existsByEmailAndIdNot(form.getEmail(), form.getId().toString())) {
                throw new ValidationException("邮箱已存在，请使用其他邮箱");
            }
        }
        GenderValues.validateOptional(form.getGender());
    }

    private AdminUserDto toDto(User user) {
        AdminUserDto dto = new AdminUserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRealName(user.getRealName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setGender(user.getGender());
        dto.setPosition(user.getPosition());
        dto.setStatus(user.getStatus());
        dto.setSuperAdmin(user.isSuperAdmin());
        dto.setOrgName(user.getOrgName());
        dto.setOrgName1(user.getOrgName1());
        dto.setOrgName2(user.getOrgName2());
        dto.setOrganizationDisplayName(buildOrganizationDisplayName(user));
        dto.setCreatedAt(user.getCreatedAt());
        dto.setUpdatedAt(user.getUpdatedAt());
        if (user.getRoles() != null) {
            dto.setRoleNames(user.getRoles().stream().map(Role::getName).collect(Collectors.toList()));
            dto.setRoleIds(user.getRoles().stream().map(r -> r.getId().toString()).collect(Collectors.toList()));
        }
        if (user.getOrgCode() != null && organizationService != null) {
            Organization org = organizationService.findByOrgCode(user.getOrgCode());
            if (org != null) {
                dto.setOrganizationId(org.getId().toString());
            }
        }
        return dto;
    }

    private void initializeRoles(Collection<User> users) {
        if (users == null) {
            return;
        }
        for (User user : users) {
            if (user != null && user.getRoles() != null) {
                user.getRoles().size();
            }
        }
    }

    private void updateUserRoles(User user, List<String> roleIds, boolean creating) {
        boolean actorIsSuperAdmin = currentUserIsSuperAdmin();
        boolean targetHadAdmin = !creating && userHasAdminRole(user);
        Set<Role> roles = new HashSet<>();
        if (roleIds != null) {
            for (String roleId : roleIds) {
                if (roleId == null || roleId.isBlank()) {
                    continue;
                }
                Role role = roleService.findById(UUID.fromString(roleId));
                if (role != null) {
                    if (RoleConstants.ADMIN_CODE.equals(role.getCode()) && !actorIsSuperAdmin && !targetHadAdmin) {
                        throw new ValidationException("只有超级管理员可以授予管理员角色");
                    }
                    roles.add(role);
                }
            }
        }
        if (!actorIsSuperAdmin && targetHadAdmin) {
            user.getRoles().stream()
                    .filter(role -> RoleConstants.ADMIN_CODE.equals(role.getCode()))
                    .forEach(roles::add);
        }
        user.setRoles(roles);
    }

    private static boolean userHasAdminRole(User user) {
        if (user.getRoles() == null) {
            return false;
        }
        return user.getRoles().stream().anyMatch(role -> RoleConstants.ADMIN_CODE.equals(role.getCode()));
    }

    private boolean currentUserIsSuperAdmin() {
        User actor = userService.findByUsername(AdminApiSupport.currentUsername());
        return actor != null && actor.isSuperAdmin();
    }

    private void setOrganizationCodes(User user, String organizationId) {
        if (organizationId == null || organizationId.isBlank() || organizationService == null) {
            user.setOrgCode(null);
            user.setOrgCode1(null);
            user.setOrgCode2(null);
            return;
        }
        Organization org = organizationService.findById(UUID.fromString(organizationId));
        if (org == null) {
            user.setOrgCode(null);
            user.setOrgCode1(null);
            user.setOrgCode2(null);
            return;
        }
        Organization current = org;
        String[] codes = new String[3];
        int level = 0;
        while (current != null && level < 3) {
            if (current.getOrgCode() != null && !current.getOrgCode().isBlank()) {
                codes[level] = current.getOrgCode();
                level++;
            }
            if (current.getParent() != null) {
                current = organizationService.findById(current.getParent().getId());
            } else {
                current = null;
            }
        }
        user.setOrgCode(codes[0]);
        user.setOrgCode1(codes[1]);
        user.setOrgCode2(codes[2]);
    }

    private String buildOrganizationDisplayName(User user) {
        List<String> names = new ArrayList<>();
        if (user.getOrgName2() != null && !user.getOrgName2().isEmpty()) {
            names.add(user.getOrgName2());
        }
        if (user.getOrgName1() != null && !user.getOrgName1().isEmpty()) {
            names.add(user.getOrgName1());
        }
        if (user.getOrgName() != null && !user.getOrgName().isEmpty()) {
            names.add(user.getOrgName());
        }
        return names.isEmpty() ? null : String.join(" / ", names);
    }

    private List<Organization> buildOrganizationTree(List<Organization> allOrgs) {
        Map<UUID, Organization> orgMap = new HashMap<>();
        Map<UUID, List<Organization>> childrenMap = new HashMap<>();
        for (Organization org : allOrgs) {
            orgMap.put(org.getId(), org);
            childrenMap.put(org.getId(), new ArrayList<>());
        }
        List<Organization> roots = new ArrayList<>();
        for (Organization org : allOrgs) {
            if (org.getParent() == null) {
                roots.add(org);
            } else {
                UUID parentId = org.getParent().getId();
                if (childrenMap.containsKey(parentId)) {
                    childrenMap.get(parentId).add(org);
                }
            }
        }
        for (Organization root : roots) {
            setChildrenRecursively(root, childrenMap);
        }
        roots.sort(Comparator
                .comparing((Organization o) -> o.getSortOrder() != null ? o.getSortOrder() : 0)
                .thenComparing(Organization::getName));
        return roots;
    }

    private void setChildrenRecursively(Organization org, Map<UUID, List<Organization>> childrenMap) {
        List<Organization> children = childrenMap.get(org.getId());
        if (children != null && !children.isEmpty()) {
            children.sort(Comparator
                    .comparing((Organization o) -> o.getSortOrder() != null ? o.getSortOrder() : 0)
                    .thenComparing(Organization::getName));
            org.setChildren(children);
            for (Organization child : children) {
                setChildrenRecursively(child, childrenMap);
            }
        } else if (org.getChildren() == null) {
            org.setChildren(new ArrayList<>());
        }
    }

    private List<Organization> flattenOrgTree(List<Organization> roots, int depth) {
        List<Organization> result = new ArrayList<>();
        for (Organization org : roots) {
            result.add(org);
            if (org.getChildren() != null && !org.getChildren().isEmpty()) {
                result.addAll(flattenOrgTree(org.getChildren(), depth + 1));
            }
        }
        return result;
    }

    private String buildOrgLabel(Organization org) {
        LinkedList<String> names = new LinkedList<>();
        Organization current = org;
        int level = 0;
        while (current != null && level < 3) {
            names.addFirst(current.getName());
            if (current.getParent() != null && organizationService != null) {
                current = organizationService.findById(current.getParent().getId());
            } else {
                current = null;
            }
            level++;
        }
        return String.join(" / ", names);
    }
}
