package com.appsbj.starter.util;

import com.appsbj.starter.dto.SingleSessionForm;
import com.appsbj.starter.security.session.SingleSessionConfigKeys;
import com.appsbj.starter.security.session.SingleSessionConfigProvider;
import com.appsbj.starter.system.entity.SystemConfig;
import com.appsbj.starter.system.service.SystemConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 单设备登录配置桥接：system_configs → SingleSessionService
 */
@Component
public class SingleSessionConfigUtil implements SingleSessionConfigProvider {

    private static final Logger logger = LoggerFactory.getLogger(SingleSessionConfigUtil.class);
    private static final boolean DEFAULT_ENABLED = false;

    @Autowired
    private SystemConfigService systemConfigService;

    @Override
    public boolean isSingleSessionEnabled() {
        return readBoolean(SingleSessionConfigKeys.ENABLED, DEFAULT_ENABLED);
    }

    public SingleSessionForm buildForm() {
        SingleSessionForm form = new SingleSessionForm();
        form.setEnabled(isSingleSessionEnabled());
        return form;
    }

    public void saveForm(SingleSessionForm form) {
        saveBooleanConfig(
                SingleSessionConfigKeys.ENABLED,
                "单设备登录限制开关",
                form.isEnabled());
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
            logger.error("读取单设备登录配置失败，key={}", key, e);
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
}
