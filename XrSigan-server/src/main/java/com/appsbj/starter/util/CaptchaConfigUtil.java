package com.appsbj.starter.util;

import com.appsbj.starter.security.captcha.CaptchaService;
import com.appsbj.starter.system.entity.SystemConfig;
import com.appsbj.starter.system.service.SystemConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 验证码配置工具类
 * 从系统配置中读取验证码开关
 * 实现 CaptchaService.CaptchaConfigProvider 接口，让 CaptchaService 自动从数据库读取配置
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@Component
public class CaptchaConfigUtil implements CaptchaService.CaptchaConfigProvider {
    
    private static final Logger logger = LoggerFactory.getLogger(CaptchaConfigUtil.class);
    
    /**
     * 验证码开关配置键
     */
    public static final String CONFIG_KEY_CAPTCHA_ENABLED = "login.captcha.enabled";
    
    /**
     * 默认值：启用验证码
     */
    private static final boolean DEFAULT_CAPTCHA_ENABLED = true;
    
    @Autowired
    private SystemConfigService systemConfigService;
    
    /**
     * 检查验证码是否启用
     * 
     * @return true 如果启用，false 如果禁用
     */
    public boolean isCaptchaEnabled() {
        try {
            Optional<SystemConfig> configOpt = systemConfigService.findByConfigKey(CONFIG_KEY_CAPTCHA_ENABLED);
            
            if (configOpt.isPresent()) {
                SystemConfig config = configOpt.get();
                String value = config.getConfigValue();
                
                // 如果是 BOOLEAN 类型，直接解析
                if (config.getValueType() == SystemConfig.ValueType.BOOLEAN) {
                    return Boolean.parseBoolean(value);
                }
                
                // 如果是 TEXT 类型，尝试解析
                if (value != null) {
                    String lowerValue = value.trim().toLowerCase();
                    return "true".equals(lowerValue) || "1".equals(lowerValue) || "yes".equals(lowerValue) || "on".equals(lowerValue);
                }
            }
            
            // 配置不存在，返回默认值
            return DEFAULT_CAPTCHA_ENABLED;
            
        } catch (Exception e) {
            logger.error("读取验证码配置失败，使用默认值: {}", DEFAULT_CAPTCHA_ENABLED, e);
            return DEFAULT_CAPTCHA_ENABLED;
        }
    }
}

