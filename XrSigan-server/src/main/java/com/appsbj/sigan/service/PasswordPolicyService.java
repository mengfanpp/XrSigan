package com.appsbj.sigan.service;

import com.appsbj.sigan.system.entity.SystemConfig;
import com.appsbj.sigan.system.service.SystemConfigService;
import com.appsbj.sigan.user.dto.PasswordRuleConfig;
import com.appsbj.sigan.user.service.PasswordValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 密码策略相关服务，集中管理策略配置读取逻辑。
 */
@Service
public class PasswordPolicyService {

    private static final Logger logger = LoggerFactory.getLogger(PasswordPolicyService.class);

    private static final String CONFIG_KEY_PASSWORD_EXPIRATION_DAYS = "password.expiration.days";
    private static final int DEFAULT_EXPIRATION_DAYS = 90;
    private static final int DEFAULT_MIN_LENGTH = 6;
    private static final String DEFAULT_PASSWORD_HINT = "请按系统密码策略设置密码";

    @Autowired(required = false)
    private SystemConfigService systemConfigService;

    @Autowired(required = false)
    private PasswordValidator passwordValidator;

    public int getPasswordExpirationDays() {
        if (systemConfigService == null) {
            return DEFAULT_EXPIRATION_DAYS;
        }
        try {
            return systemConfigService.findByConfigKey(CONFIG_KEY_PASSWORD_EXPIRATION_DAYS)
                    .filter(c -> c.getConfigValue() != null && c.getValueType() == SystemConfig.ValueType.NUMBER)
                    .map(c -> Integer.parseInt(c.getConfigValue().trim()))
                    .orElse(DEFAULT_EXPIRATION_DAYS);
        } catch (Exception e) {
            logger.warn("读取 {} 失败: {}", CONFIG_KEY_PASSWORD_EXPIRATION_DAYS, e.getMessage());
            return DEFAULT_EXPIRATION_DAYS;
        }
    }

    public String getPasswordHint() {
        if (passwordValidator == null) {
            return DEFAULT_PASSWORD_HINT;
        }
        try {
            String hint = passwordValidator.getPasswordHint();
            if (hint == null || hint.trim().isEmpty()) {
                return DEFAULT_PASSWORD_HINT;
            }
            return hint;
        } catch (Exception e) {
            logger.warn("读取密码提示失败: {}", e.getMessage());
            return DEFAULT_PASSWORD_HINT;
        }
    }

    public int getPasswordMinLength() {
        if (passwordValidator == null) {
            return DEFAULT_MIN_LENGTH;
        }
        try {
            com.appsbj.sigan.user.dto.PasswordRuleConfig rule = passwordValidator.getPasswordRule();
            if (rule != null && rule.getMinLength() != null) {
                return rule.getMinLength();
            }
        } catch (Exception e) {
            logger.warn("读取密码最小长度失败: {}", e.getMessage());
        }
        return DEFAULT_MIN_LENGTH;
    }

    /**
     * 完整的密码规则。前端先做 SHA-256 再提交，后端无法校验明文，需要把规则交给前端校验。
     *
     * @return 未配置规则时返回 null
     */
    public Map<String, Object> getPasswordRule() {
        if (passwordValidator == null) {
            return null;
        }
        try {
            PasswordRuleConfig rule = passwordValidator.getPasswordRule();
            if (rule == null) {
                return null;
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("minLength", rule.getMinLength() != null ? rule.getMinLength() : DEFAULT_MIN_LENGTH);
            result.put("maxLength", rule.getMaxLength());
            result.put("requireDigit", Boolean.TRUE.equals(rule.getRequireDigit()));
            result.put("requireLowercase", Boolean.TRUE.equals(rule.getRequireLowercase()));
            result.put("requireUppercase", Boolean.TRUE.equals(rule.getRequireUppercase()));
            result.put("requireSpecialChar", Boolean.TRUE.equals(rule.getRequireSpecialChar()));
            return result;
        } catch (Exception e) {
            logger.warn("读取密码规则失败: {}", e.getMessage());
            return null;
        }
    }
}
