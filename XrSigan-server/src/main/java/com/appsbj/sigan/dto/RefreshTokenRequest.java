package com.appsbj.sigan.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 刷新Token请求DTO
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public class RefreshTokenRequest {
    
    @NotBlank(message = "Refresh Token不能为空")
    private String refreshToken;

    /** 退出登录时可选，用于立刻吊销当前 access token */
    private String accessToken;
    
    public RefreshTokenRequest() {
    }
    
    public RefreshTokenRequest(String refreshToken) {
        this.refreshToken = refreshToken;
    }
    
    public String getRefreshToken() {
        return refreshToken;
    }
    
    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }
}

