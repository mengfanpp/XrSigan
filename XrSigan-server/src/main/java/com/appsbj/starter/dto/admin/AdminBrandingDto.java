package com.appsbj.starter.dto.admin;

import java.util.Map;

/**
 * 管理端公开品牌信息（登录页可用）
 */
public class AdminBrandingDto {

    private String systemName;
    private String systemVersion;
    /** 登录是否需要图形验证码 */
    private boolean captchaEnabled;

    public AdminBrandingDto() {
    }

    public AdminBrandingDto(String systemName, String systemVersion) {
        this.systemName = systemName;
        this.systemVersion = systemVersion;
    }

    public AdminBrandingDto(String systemName, String systemVersion, boolean captchaEnabled) {
        this.systemName = systemName;
        this.systemVersion = systemVersion;
        this.captchaEnabled = captchaEnabled;
    }

    public String getSystemName() {
        return systemName;
    }

    public void setSystemName(String systemName) {
        this.systemName = systemName;
    }

    public String getSystemVersion() {
        return systemVersion;
    }

    public void setSystemVersion(String systemVersion) {
        this.systemVersion = systemVersion;
    }

    public boolean isCaptchaEnabled() {
        return captchaEnabled;
    }

    public void setCaptchaEnabled(boolean captchaEnabled) {
        this.captchaEnabled = captchaEnabled;
    }
}
