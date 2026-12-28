package com.appsbj.starter.ai.service;

import com.appsbj.starter.config.ai.AiModuleProperties;
import com.appsbj.starter.user.entity.User;
import com.appsbj.starter.user.service.UserService;
import com.appsbj.starter.util.http.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * 为一次对话请求创建 Tool 会话，并带上当前用户与请求信息供审计。
 */
@Component
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiToolCallSupport {

    private final AiModuleProperties moduleProperties;
    private final ObjectProvider<AiToolAuditService> auditService;
    private final ObjectProvider<UserService> userService;

    public AiToolCallSupport(AiModuleProperties moduleProperties,
                             ObjectProvider<AiToolAuditService> auditService,
                             ObjectProvider<UserService> userService) {
        this.moduleProperties = moduleProperties;
        this.auditService = auditService;
        this.userService = userService;
    }

    public AiToolCallSession open(String username, UUID conversationId, AiToolEventSink sink) {
        AiModuleProperties.Tools tools = moduleProperties.getTools();
        HttpServletRequest request = currentRequest();
        return new AiToolCallSession(
                sink,
                auditService.getIfAvailable(),
                tools.getMaxRounds(),
                tools.getTimeoutMs(),
                resolveUserId(username),
                conversationId,
                username,
                request != null ? HttpUtil.getClientIpAddress(request) : null,
                request != null ? request.getHeader("User-Agent") : null);
    }

    private UUID resolveUserId(String username) {
        UserService service = userService.getIfAvailable();
        if (service == null || username == null) {
            return null;
        }
        try {
            User user = service.findByUsername(username);
            return user != null ? user.getId() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }
}
