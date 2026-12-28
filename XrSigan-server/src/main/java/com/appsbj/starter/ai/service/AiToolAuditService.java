package com.appsbj.starter.ai.service;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.system.entity.OperationLog;
import com.appsbj.starter.system.service.OperationLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 把每次只读 Tool 调用写入操作日志，便于事后追查谁在何时查了什么。
 */
@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
public class AiToolAuditService {

    private static final Logger log = LoggerFactory.getLogger(AiToolAuditService.class);
    private static final ObjectMapper MAPPER = JsonMapper.shared();

    private final ObjectProvider<OperationLogService> operationLogService;

    public AiToolAuditService(ObjectProvider<OperationLogService> operationLogService) {
        this.operationLogService = operationLogService;
    }

    public void record(UUID userId,
                       UUID conversationId,
                       String username,
                       String ipAddress,
                       String userAgent,
                       AiToolEvent event,
                       long durationMs) {
        OperationLogService service = operationLogService.getIfAvailable();
        if (service == null || event == null) {
            return;
        }
        try {
            OperationLog row = new OperationLog();
            row.setUserId(userId);
            row.setOperation(trimOperation("AI调用工具：" + (event.label() != null ? event.label() : event.name())));
            row.setResourceType("ai");
            row.setResourceId(conversationId);
            row.setIpAddress(ipAddress);
            row.setUserAgent(userAgent);
            row.setDetails(detailsJson(username, event, durationMs));
            row.setStatus(BaseObj.ENABLED);
            service.save(row);
        } catch (Exception e) {
            log.warn("AI Tool 审计写入失败 tool={} conversationId={}: {}",
                    event.name(), conversationId, e.getMessage());
        }
    }

    private static String detailsJson(String username, AiToolEvent event, long durationMs) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("username", username);
        details.put("tool", event.name());
        details.put("label", event.label());
        details.put("status", event.status());
        if (event.arguments() != null) {
            details.put("arguments", event.arguments());
        }
        if (event.summary() != null) {
            details.put("summary", event.summary());
        }
        if (event.error() != null) {
            details.put("error", event.error());
        }
        details.put("durationMs", durationMs);
        try {
            return MAPPER.writeValueAsString(details);
        } catch (Exception e) {
            return "{\"tool\":\"" + event.name() + "\",\"status\":\"" + event.status() + "\"}";
        }
    }

    private static String trimOperation(String operation) {
        if (operation == null) {
            return "AI调用工具";
        }
        return operation.length() <= 100 ? operation : operation.substring(0, 100);
    }
}
