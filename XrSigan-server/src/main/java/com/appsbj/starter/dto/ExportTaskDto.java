package com.appsbj.starter.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 导出任务DTO
 * 
 * @author XrSigan
 * @version 1.0.0
 */
public class ExportTaskDto {
    
    /**
     * 任务ID
     */
    private UUID taskId;
    
    /**
     * 任务状态：PROCESSING(处理中), COMPLETED(已完成), FAILED(失败)
     */
    private String status;
    
    /**
     * 文件路径
     */
    private String filePath;
    
    /**
     * 文件名
     */
    private String fileName;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 完成时间
     */
    private LocalDateTime completedAt;
    
    /**
     * 错误信息
     */
    private String errorMessage;
    
    /**
     * 总记录数
     */
    private Long totalRecords;
    
    /**
     * 已处理记录数
     */
    private Long processedRecords;
    
    public ExportTaskDto() {
    }
    
    public ExportTaskDto(UUID taskId) {
        this.taskId = taskId;
        this.status = "PROCESSING";
        this.createdAt = LocalDateTime.now();
        this.processedRecords = 0L;
    }
    
    // Getters and Setters
    public UUID getTaskId() {
        return taskId;
    }
    
    public void setTaskId(UUID taskId) {
        this.taskId = taskId;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getFilePath() {
        return filePath;
    }
    
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }
    
    public String getFileName() {
        return fileName;
    }
    
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
    
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
    
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
    
    public Long getTotalRecords() {
        return totalRecords;
    }
    
    public void setTotalRecords(Long totalRecords) {
        this.totalRecords = totalRecords;
    }
    
    public Long getProcessedRecords() {
        return processedRecords;
    }
    
    public void setProcessedRecords(Long processedRecords) {
        this.processedRecords = processedRecords;
    }
}

