package com.appsbj.sigan.config.ai;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 模块权限定义（仅 {@code app.ai.enabled=true} 时注册）。
 */
public final class AiPermissionDefinitions {

    private AiPermissionDefinitions() {
    }

    public static final Map<String, String> RESOURCE_DISPLAY_NAMES;

    public static final Map<String, String[]> SPECIAL_URL_PERMISSIONS;

    public static final List<String[]> PERMISSION_DEFINITIONS;

    static {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("ai", "AI 助手");
        RESOURCE_DISPLAY_NAMES = Collections.unmodifiableMap(names);

        Map<String, String[]> special = new LinkedHashMap<>();
        special.put("/ai/chat", new String[]{"ai", "chat"});
        special.put("/ai/chat/stream", new String[]{"ai", "chat"});
        special.put("/ai/conversations", new String[]{"ai", "chat"});
        special.put("/ai/conversations/*", new String[]{"ai", "chat"});
        special.put("/ai/knowledge/status", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/reindex", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/dirs", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/libraries", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/libraries/*", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/libraries/*/dirs", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/files", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/files/from-url", new String[]{"ai", "knowledge"});
        special.put("/ai/knowledge/files/*", new String[]{"ai", "knowledge"});
        special.put("/ai/settings", new String[]{"ai", "settings"});
        special.put("/ai/settings/test", new String[]{"ai", "settings"});
        SPECIAL_URL_PERMISSIONS = Collections.unmodifiableMap(special);

        PERMISSION_DEFINITIONS = Collections.unmodifiableList(Arrays.<String[]>asList(
                new String[]{"ai.chat", "使用 AI 对话", "ai", "chat"},
                new String[]{"ai.settings", "管理 AI 配置", "ai", "settings"},
                new String[]{"ai.knowledge", "管理 AI 知识库", "ai", "knowledge"}
        ));
    }
}
