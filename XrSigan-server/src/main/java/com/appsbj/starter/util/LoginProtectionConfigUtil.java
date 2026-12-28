package com.appsbj.starter.util;

import com.appsbj.starter.dto.LoginRateLimitForm;
import com.appsbj.starter.security.security.LoginProtectionConfigKeys;
import com.appsbj.starter.security.security.LoginProtectionConfigProvider;
import com.appsbj.starter.security.security.LoginProtectionSettings;
import com.appsbj.starter.system.entity.SystemConfig;
import com.appsbj.starter.system.service.SystemConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 登录限流配置桥接：system_configs → LoginProtectionService
 */
@Component
public class LoginProtectionConfigUtil implements LoginProtectionConfigProvider {

    private static final Logger logger = LoggerFactory.getLogger(LoginProtectionConfigUtil.class);
    private static final boolean DEFAULT_ENABLED = true;

    @Autowired
    private SystemConfigService systemConfigService;

    @Override
    public boolean isProtectionEnabled() {
        return readBoolean(LoginProtectionConfigKeys.ENABLED, DEFAULT_ENABLED);
    }

    @Override
    public LoginProtectionSettings getSettings() {
        Optional<SystemConfig> configOpt = systemConfigService.findByConfigKey(LoginProtectionConfigKeys.CONFIG);
        if (configOpt.isPresent() && configOpt.get().getConfigValue() != null) {
            return LoginProtectionSettings.fromJson(configOpt.get().getConfigValue());
        }
        return LoginProtectionSettings.defaults();
    }

    public LoginRateLimitForm buildForm() {
        LoginRateLimitForm form = new LoginRateLimitForm();
        form.setEnabled(isProtectionEnabled());

        LoginProtectionSettings settings = getSettings();
        form.setFailOpen(settings.isFailOpen());

        LoginProtectionSettings.ChannelSettings web = settings.getWeb();
        form.setWebEnabled(web.isEnabled());
        form.setWebBurstEnabled(web.getBurst().isEnabled());
        form.setWebBurstLimit(web.getBurst().getLimit());
        form.setWebBurstWindowSeconds(web.getBurst().getWindowSeconds());
        form.setWebSustainedEnabled(web.getSustained().isEnabled());
        form.setWebSustainedLimit(web.getSustained().getLimit());
        form.setWebSustainedWindowSeconds(web.getSustained().getWindowSeconds());
        form.setWebBlockSeconds(web.getBlockSeconds());
        form.setWebMaxFailedAttempts(web.getMaxFailedAttempts());
        form.setWebLockDurationSeconds(web.getLockDurationSeconds());

        LoginProtectionSettings.ChannelSettings api = settings.getApi();
        form.setApiEnabled(api.isEnabled());
        form.setApiBurstEnabled(api.getBurst().isEnabled());
        form.setApiBurstLimit(api.getBurst().getLimit());
        form.setApiBurstWindowSeconds(api.getBurst().getWindowSeconds());
        form.setApiSustainedEnabled(api.getSustained().isEnabled());
        form.setApiSustainedLimit(api.getSustained().getLimit());
        form.setApiSustainedWindowSeconds(api.getSustained().getWindowSeconds());
        form.setApiBlockSeconds(api.getBlockSeconds());
        form.setApiMaxFailedAttempts(api.getMaxFailedAttempts());
        form.setApiLockDurationSeconds(api.getLockDurationSeconds());
        return form;
    }

    public void saveForm(LoginRateLimitForm form) {
        saveBooleanConfig(
                LoginProtectionConfigKeys.ENABLED,
                "登录限流总开关",
                form.isEnabled());

        LoginProtectionSettings settings = new LoginProtectionSettings();
        settings.setFailOpen(form.isFailOpen());
        settings.setWeb(toChannelSettings(
                form.isWebEnabled(),
                form.isWebBurstEnabled(), form.getWebBurstLimit(), form.getWebBurstWindowSeconds(),
                form.isWebSustainedEnabled(), form.getWebSustainedLimit(), form.getWebSustainedWindowSeconds(),
                form.getWebBlockSeconds(), form.getWebMaxFailedAttempts(), form.getWebLockDurationSeconds()));
        settings.setApi(toChannelSettings(
                form.isApiEnabled(),
                form.isApiBurstEnabled(), form.getApiBurstLimit(), form.getApiBurstWindowSeconds(),
                form.isApiSustainedEnabled(), form.getApiSustainedLimit(), form.getApiSustainedWindowSeconds(),
                form.getApiBlockSeconds(), form.getApiMaxFailedAttempts(), form.getApiLockDurationSeconds()));

        saveJsonConfig(
                LoginProtectionConfigKeys.CONFIG,
                "登录限流详细配置（Web/API）",
                settings.toJson());
    }

    private LoginProtectionSettings.ChannelSettings toChannelSettings(
            boolean enabled,
            boolean burstEnabled, int burstLimit, int burstWindowSeconds,
            boolean sustainedEnabled, int sustainedLimit, int sustainedWindowSeconds,
            int blockSeconds, int maxFailedAttempts, int lockDurationSeconds) {
        LoginProtectionSettings.ChannelSettings channel = new LoginProtectionSettings.ChannelSettings();
        channel.setEnabled(enabled);
        channel.setBurst(new LoginProtectionSettings.RateLimitRule(burstEnabled, burstLimit, burstWindowSeconds));
        channel.setSustained(new LoginProtectionSettings.RateLimitRule(sustainedEnabled, sustainedLimit, sustainedWindowSeconds));
        channel.setBlockSeconds(blockSeconds);
        channel.setMaxFailedAttempts(maxFailedAttempts);
        channel.setLockDurationSeconds(lockDurationSeconds);
        return channel;
    }

    private boolean readBoolean(String key, boolean defaultValue) {
        try {
            Optional<SystemConfig> configOpt = systemConfigService.findByConfigKey(key);
            if (configOpt.isEmpty()) {
                return defaultValue;
            }
            String value = configOpt.get().getConfigValue();
            if (value == null) {
                return defaultValue;
            }
            String normalized = value.trim().toLowerCase();
            return "true".equals(normalized) || "1".equals(normalized) || "yes".equals(normalized) || "on".equals(normalized);
        } catch (Exception e) {
            logger.error("读取登录限流配置失败，key={}", key, e);
            return defaultValue;
        }
    }

    private void saveBooleanConfig(String key, String description, boolean value) {
        SystemConfig config = systemConfigService.findEntityByConfigKey(key).orElseGet(SystemConfig::new);
        config.setConfigKey(key);
        config.setDescription(description);
        config.setValueType(SystemConfig.ValueType.BOOLEAN);
        config.setConfigValue(value ? "true" : "false");
        systemConfigService.save(config);
    }

    private void saveJsonConfig(String key, String description, String json) {
        SystemConfig config = systemConfigService.findEntityByConfigKey(key).orElseGet(SystemConfig::new);
        config.setConfigKey(key);
        config.setDescription(description);
        config.setValueType(SystemConfig.ValueType.JSON);
        config.setConfigValue(json);
        systemConfigService.save(config);
    }
}
