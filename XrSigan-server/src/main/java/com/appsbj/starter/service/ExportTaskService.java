package com.appsbj.starter.service;

import com.appsbj.starter.dto.ExportTaskDto;

import java.util.UUID;

/**
 * 导出任务服务接口
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public interface ExportTaskService {
    
    /**
     * 创建导出任务
     * 
     * @return 任务DTO
     */
    ExportTaskDto createTask();
    
    /**
     * 获取任务状态
     * 
     * @param taskId 任务ID
     * @return 任务DTO
     */
    ExportTaskDto getTask(UUID taskId);
    
    /**
     * 更新任务状态
     * 
     * @param taskId 任务ID
     * @param status 状态
     */
    void updateTaskStatus(UUID taskId, String status);
    
    /**
     * 更新任务进度
     * 
     * @param taskId 任务ID
     * @param processedRecords 已处理记录数
     */
    void updateTaskProgress(UUID taskId, Long processedRecords);
    
    /**
     * 完成任务
     * 
     * @param taskId 任务ID
     * @param filePath 文件路径
     * @param fileName 文件名
     * @param totalRecords 总记录数
     */
    void completeTask(UUID taskId, String filePath, String fileName, Long totalRecords);
    
    /**
     * 标记任务失败
     * 
     * @param taskId 任务ID
     * @param errorMessage 错误信息
     */
    void failTask(UUID taskId, String errorMessage);
    
    /**
     * 清理过期任务（删除文件）
     * 
     * @param expireHours 过期小时数
     */
    void cleanExpiredTasks(int expireHours);
}
