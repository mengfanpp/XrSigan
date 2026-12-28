package com.appsbj.starter.service;

import com.appsbj.starter.system.entity.OperationLog;
import com.appsbj.starter.user.entity.User;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 操作日志Excel导出服务接口
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public interface OperationLogExportService {
    
    /**
     * 异步导出操作日志到Excel
     * 
     * @param taskId 任务ID
     * @param resourceType 资源类型（可选）
     * @param operatorKeyword 操作人关键字（可选）
     * @param startTime 开始时间（可选）
     * @param endTime 结束时间（可选）
     * @param userMap 用户映射（用于显示用户名）
     * @param resourceTypeMap 资源类型映射（用于显示中文）
     */
    void exportToExcelAsync(UUID taskId, String resourceType, String operatorKeyword, 
                           LocalDateTime startTime, LocalDateTime endTime,
                           java.util.Map<UUID, User> userMap,
                           java.util.Map<String, String> resourceTypeMap);
}
