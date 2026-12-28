package com.appsbj.starter.dto;

/**
 * 登录响应DTO
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public class LoginResponse {
    
    private String token; // Access Token
    private String refreshToken; // Refresh Token
    private String tokenType = "Bearer";
    private Long expiresIn; // Token过期时间（秒）
    private UserInfoDto user; // 精简的用户信息
    
    public LoginResponse() {
    }
    
    public LoginResponse(String token, String refreshToken, UserInfoDto user, Long expiresIn) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.user = user;
        this.expiresIn = expiresIn;
    }
    
    // 兼容旧版本构造函数（已废弃，保留用于兼容）
    @Deprecated
    public LoginResponse(String token, Object user) {
        this.token = token;
        // 此构造函数已废弃，不再使用
    }
    
    public String getToken() {
        return token;
    }
    
    public void setToken(String token) {
        this.token = token;
    }
    
    public String getTokenType() {
        return tokenType;
    }
    
    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }
    
    public UserInfoDto getUser() {
        return user;
    }
    
    public void setUser(UserInfoDto user) {
        this.user = user;
    }
    
    public String getRefreshToken() {
        return refreshToken;
    }
    
    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
    
    public Long getExpiresIn() {
        return expiresIn;
    }
    
    public void setExpiresIn(Long expiresIn) {
        this.expiresIn = expiresIn;
    }
}

