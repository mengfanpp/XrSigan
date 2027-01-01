package com.appsbj.sigan.dto.admin;

import com.appsbj.sigan.dto.UserInfoDto;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 登录后管理端启动数据：品牌、模块开关、菜单权限、动作权限、当前用户
 */
public class AdminBootstrapDto {

    private AdminBrandingDto branding;
    private boolean cmsEnabled;
    private boolean workflowEnabled;
    private boolean aiEnabled;
    private Map<String, Boolean> menuPermissions = new HashMap<>();
    /** 已授权的动作权限码，如 users.delete、users.status（超管为全部定义） */
    private Set<String> permissions = new HashSet<>();
    private UserInfoDto user;
    /** 当前密码已过期或仍是演示默认密码时为 true */
    private boolean passwordExpired;

    public AdminBrandingDto getBranding() {
        return branding;
    }

    public void setBranding(AdminBrandingDto branding) {
        this.branding = branding;
    }

    public boolean isCmsEnabled() {
        return cmsEnabled;
    }

    public void setCmsEnabled(boolean cmsEnabled) {
        this.cmsEnabled = cmsEnabled;
    }

    public boolean isWorkflowEnabled() {
        return workflowEnabled;
    }

    public void setWorkflowEnabled(boolean workflowEnabled) {
        this.workflowEnabled = workflowEnabled;
    }

    public boolean isAiEnabled() {
        return aiEnabled;
    }

    public void setAiEnabled(boolean aiEnabled) {
        this.aiEnabled = aiEnabled;
    }

    public Map<String, Boolean> getMenuPermissions() {
        return menuPermissions;
    }

    public void setMenuPermissions(Map<String, Boolean> menuPermissions) {
        this.menuPermissions = menuPermissions;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(Set<String> permissions) {
        this.permissions = permissions != null ? permissions : new HashSet<>();
    }

    public UserInfoDto getUser() {
        return user;
    }

    public void setUser(UserInfoDto user) {
        this.user = user;
    }

    public boolean isPasswordExpired() {
        return passwordExpired;
    }

    public void setPasswordExpired(boolean passwordExpired) {
        this.passwordExpired = passwordExpired;
    }
}
