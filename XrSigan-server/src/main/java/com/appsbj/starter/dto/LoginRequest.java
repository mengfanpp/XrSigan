package com.appsbj.starter.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求DTO
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public class LoginRequest {
    
    @NotBlank(message = "用户名不能为空")
    @JsonProperty("username")
    private String username;
    
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 验证码文本（启用 login.captcha 时必填） */
    private String captcha;

    /** 验证码挑战 ID（与 GET /api/v1/auth/captcha 返回的 captchaId 对应） */
    private String captchaId;
    
    public LoginRequest() {
    }
    
    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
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

    public String getCaptcha() {
        return captcha;
    }

    public void setCaptcha(String captcha) {
        this.captcha = captcha;
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public void setCaptchaId(String captchaId) {
        this.captchaId = captchaId;
    }
}

