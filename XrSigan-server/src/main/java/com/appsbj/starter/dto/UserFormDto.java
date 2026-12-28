package com.appsbj.starter.dto;

import com.appsbj.starter.base.entity.BaseObj;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;


/**
 * 用户表单DTO
 * 用于用户创建和编辑表单验证
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public class UserFormDto {
    
    private UUID id;
    
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度必须在3-50个字符之间")
    private String username;
    
    private String password;
    
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
    
    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 100, message = "真实姓名长度不能超过100个字符")
    private String realName;
    
    @Size(max = 20, message = "手机号长度不能超过20个字符")
    private String phone;
    
    /**
     * 选择的组织机构ID（用于设置三级部门编码）
     */
    private String organizationId;
    
    /**
     * 组织机构显示名称（例如：总部 / 分支机构 / 部门 / 团队）
     * 仅用于前端展示
     */
    private String organizationName;
    
    @Size(max = 100, message = "职位名称长度不能超过100个字符")
    private String position;
    
    @NotNull(message = "请选择用户状态")
    private Integer status = BaseObj.ENABLED;
    
    // 角色ID列表（支持多选）
    private java.util.List<String> roleIds = new java.util.ArrayList<>();

    /** 性别：0 女，1 男 */
    private Integer gender;
    
    // 构造函数
    public UserFormDto() {}
    
    public UserFormDto(UUID id, String username, String email, String realName) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.realName = realName;
    }
    
    // Getter和Setter方法
    public UUID getId() {
        return id;
    }
    
    public void setId(UUID id) {
        this.id = id;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getRealName() {
        return realName;
    }
    
    public void setRealName(String realName) {
        this.realName = realName;
    }
    
    public String getPhone() {
        return phone;
    }
    
    public void setPhone(String phone) {
        this.phone = phone;
    }
    
    public String getOrganizationId() {
        return organizationId;
    }
    
    public void setOrganizationId(String organizationId) {
        this.organizationId = organizationId;
    }
    
    public String getOrganizationName() {
        return organizationName;
    }
    
    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }
    
    public String getPosition() {
        return position;
    }
    
    public void setPosition(String position) {
        this.position = position;
    }
    
    public Integer getStatus() {
        return status;
    }
    
    public void setStatus(Integer status) {
        this.status = status;
    }
    
    public java.util.List<String> getRoleIds() {
        return roleIds;
    }
    
    public void setRoleIds(java.util.List<String> roleIds) {
        this.roleIds = roleIds;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }
    
    @Override
    public String toString() {
        return "UserFormDto{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", realName='" + realName + '\'' +
                '}';
    }
}
