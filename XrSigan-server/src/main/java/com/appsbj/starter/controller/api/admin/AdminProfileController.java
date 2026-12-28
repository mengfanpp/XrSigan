package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.dto.admin.AdminChangePasswordRequest;
import com.appsbj.starter.dto.admin.AdminProfileDto;
import com.appsbj.starter.dto.admin.AdminProfileUpdateRequest;
import com.appsbj.starter.service.PasswordPolicyService;
import com.appsbj.starter.user.entity.Role;
import com.appsbj.starter.user.entity.User;
import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.user.service.UserService;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/profile")
public class AdminProfileController {

    @Autowired private UserService userService;
    @Autowired private PermissionService permissionService;
    @Autowired private PasswordPolicyService passwordPolicyService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<AdminProfileDto>> profile() {
        AdminApiSupport.require(permissionService, "profile", "read");
        User user = currentUser();
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.error("用户不存在"));
        }
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDto(user)));
    }

    @GetMapping("/meta")
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "profile", "read");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("passwordHint", passwordPolicyService.getPasswordHint());
        meta.put("passwordMinLength", passwordPolicyService.getPasswordMinLength());
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @PutMapping
    @Transactional
    public ResponseEntity<ApiResponse<AdminProfileDto>> update(@Valid @RequestBody AdminProfileUpdateRequest request) {
        AdminApiSupport.require(permissionService, "profile", "update");
        User user = currentUser();
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.error("用户不存在"));
        }
        user.setRealName(request.getRealName().trim());
        user.setEmail(request.getEmail().trim());
        user.setPhone(blankToNull(request.getPhone()));
        user.setPosition(blankToNull(request.getPosition()));
        userService.save(user);
        return ResponseEntity.ok(ApiResponse.success("个人资料更新成功", toDto(user)));
    }

    @PostMapping("/change-password")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody AdminChangePasswordRequest request) {
        AdminApiSupport.require(permissionService, "profile", "password");
        User user = currentUser();
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.error("用户不存在"));
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.ok(ApiResponse.error("两次输入的密码不一致"));
        }
        if (!userService.checkPassword(user, request.getCurrentPassword())) {
            return ResponseEntity.ok(ApiResponse.error("当前密码错误"));
        }
        String error = userService.updatePassword(user, request.getNewPassword(), false);
        if (error != null) {
            return ResponseEntity.ok(ApiResponse.error(error));
        }
        return ResponseEntity.ok(ApiResponse.success("密码修改成功", null));
    }

    private User currentUser() {
        String username = AdminApiSupport.currentUsername();
        User user = userService.findByUsername(username);
        if (user == null) {
            return null;
        }
        userService.fillOrganizationNames(List.of(user));
        Hibernate.initialize(user.getRoles());
        return user;
    }

    private AdminProfileDto toDto(User user) {
        AdminProfileDto dto = new AdminProfileDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRealName(user.getRealName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setPosition(user.getPosition());
        dto.setStatus(user.getStatus());
        dto.setOrgName(user.getOrgName());
        dto.setOrgName1(user.getOrgName1());
        dto.setOrgName2(user.getOrgName2());
        dto.setOrganizationDisplayName(buildOrganizationDisplayName(user));
        dto.setCreatedAt(user.getCreatedAt());
        dto.setUpdatedAt(user.getUpdatedAt());
        if (user.getRoles() != null) {
            dto.setRoleNames(user.getRoles().stream()
                    .map(Role::getName)
                    .filter(n -> n != null && !n.isBlank())
                    .collect(Collectors.toList()));
        } else {
            dto.setRoleNames(new ArrayList<>());
        }
        return dto;
    }

    private static String buildOrganizationDisplayName(User user) {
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

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
