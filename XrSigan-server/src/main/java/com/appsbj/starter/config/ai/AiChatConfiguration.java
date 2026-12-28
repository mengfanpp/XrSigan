package com.appsbj.starter.config.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * AI Chat 模块开关标记。
 * <p>
 * {@code ChatClient} 由 {@code AiRuntimeHolder} 按 YAML/DB 配置运行时组装，
 * 不再注册启动期钉死的 ChatClient Bean（便于管理端改 key/模型后热刷新）。
 */
@Configuration
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiChatConfiguration {
}
