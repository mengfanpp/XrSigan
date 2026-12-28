package com.appsbj.starter.dto;

import com.appsbj.starter.user.entity.User;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.UUID;

/**
 * 用户信息DTO（精简版）
 * 用于API响应，只包含必要的用户信息
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL) // 忽略null值字段，不序列化到JSON
public class UserInfoDto {

    private UUID id; // 用户ID（列表和详情接口需要，me接口不需要）
    private String username;
    private String realName;
    private String email;
    private String phone;
    private String orgName; // 部门名称（用于显示）
    private String orgName1; // 第二级部门名称
    private String orgName2; // 第一级部门名称
    
    public UserInfoDto() {
    }
    
    public UserInfoDto(String username, String realName, String email) {
        this.username = username;
        this.realName = realName;
        this.email = email;
    }
    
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
    
    public String getRealName() {
        return realName;
    }
    
    public void setRealName(String realName) {
        this.realName = realName;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getPhone() {
        return phone;
    }
    
    public void setPhone(String phone) {
        this.phone = phone;
    }
    
    public String getOrgName() {
        return orgName;
    }
    
    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }
    
    public String getOrgName1() {
        return orgName1;
    }
    
    public void setOrgName1(String orgName1) {
        this.orgName1 = orgName1;
    }
    
    public String getOrgName2() {
        return orgName2;
    }
    
    public void setOrgName2(String orgName2) {
        this.orgName2 = orgName2;
    }
    
    /**
     * 将User实体转换为UserInfoDto
     * 公共静态方法，供Controller复用
     * 
     * @param user User实体
     * @return UserInfoDto
     */
    public static UserInfoDto from(User user) {
        if (user == null) {
            return null;
        }
        
        UserInfoDto dto = new UserInfoDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRealName(user.getRealName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setOrgName(user.getOrgName());
        dto.setOrgName1(user.getOrgName1());
        dto.setOrgName2(user.getOrgName2());
        return dto;
    }
}

