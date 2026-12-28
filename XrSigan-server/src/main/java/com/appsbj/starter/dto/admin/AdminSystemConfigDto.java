package com.appsbj.starter.dto.admin;

import java.util.UUID;

public class AdminSystemConfigDto {
    private UUID id;
    private String configKey;
    private String configValue;
    private String description;
    private String valueType;
    private boolean protectedKey;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }
    public String getConfigValue() { return configValue; }
    public void setConfigValue(String configValue) { this.configValue = configValue; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getValueType() { return valueType; }
    public void setValueType(String valueType) { this.valueType = valueType; }
    public boolean isProtectedKey() { return protectedKey; }
    public void setProtectedKey(boolean protectedKey) { this.protectedKey = protectedKey; }
}
