package com.appsbj.starter.dto;

/**
 * 单设备登录限制配置表单
 */
public class SingleSessionForm {

    private boolean enabled;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
