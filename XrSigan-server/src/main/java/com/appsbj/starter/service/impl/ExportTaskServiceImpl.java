package com.appsbj.starter.service.impl;

import com.appsbj.starter.dto.ExportTaskDto;
import com.appsbj.starter.service.ExportTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 导出任务服务实现类
 * 使用内存存储任务状态（生产环境建议使用Redis或数据库）
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@Service
public class ExportTaskServiceImpl implements ExportTaskService {
    
    private static final Logger logger = LoggerFactory.getLogger(ExportTaskServiceImpl.class);
    
    /**
     * 任务存储（内存）
     */
    private final Map<UUID, ExportTaskDto> taskStore = new ConcurrentHashMap<>();
    
    /**
     * 导出文件存储目录
     */
    private static final String EXPORT_DIR = System.getProperty("java.io.tmpdir") + File.separator + "operation_logs_export";
    
    static {
        // 确保导出目录存在
        try {
            Path exportPath = Paths.get(EXPORT_DIR);
            if (!Files.exists(exportPath)) {
                Files.createDirectories(exportPath);
            }
        } catch (Exception e) {
            LoggerFactory.getLogger(ExportTaskServiceImpl.class).error("创建导出目录失败", e);
        }
    }
    
    @Override
    public ExportTaskDto createTask() {
        UUID taskId = UUID.randomUUID();
        ExportTaskDto task = new ExportTaskDto(taskId);
        taskStore.put(taskId, task);
        logger.info("创建导出任务：{}", taskId);
        return task;
    }
    
    @Override
    public ExportTaskDto getTask(UUID taskId) {
        return taskStore.get(taskId);
    }
    
    @Override
    public void updateTaskStatus(UUID taskId, String status) {
        ExportTaskDto task = taskStore.get(taskId);
        if (task != null) {
            task.setStatus(status);
            logger.debug("更新任务状态：{} -> {}", taskId, status);
        }
    }
    
    @Override
    public void updateTaskProgress(UUID taskId, Long processedRecords) {
        ExportTaskDto task = taskStore.get(taskId);
        if (task != null) {
            task.setProcessedRecords(processedRecords);
        }
    }
    
    @Override
    public void completeTask(UUID taskId, String filePath, String fileName, Long totalRecords) {
        ExportTaskDto task = taskStore.get(taskId);
        if (task != null) {
            task.setStatus("COMPLETED");
            task.setFilePath(filePath);
            task.setFileName(fileName);
            task.setTotalRecords(totalRecords);
            task.setProcessedRecords(totalRecords);
            task.setCompletedAt(LocalDateTime.now());
            logger.info("任务完成：{}，文件：{}", taskId, fileName);
        }
    }
    
    @Override
    public void failTask(UUID taskId, String errorMessage) {
        ExportTaskDto task = taskStore.get(taskId);
        if (task != null) {
            task.setStatus("FAILED");
            task.setErrorMessage(errorMessage);
            task.setCompletedAt(LocalDateTime.now());
            logger.error("任务失败：{}，错误：{}", taskId, errorMessage);
        }
    }
    
    @Override
    public void cleanExpiredTasks(int expireHours) {
        LocalDateTime expireTime = LocalDateTime.now().minusHours(expireHours);
        taskStore.entrySet().removeIf(entry -> {
            ExportTaskDto task = entry.getValue();
            if (task.getCompletedAt() != null && task.getCompletedAt().isBefore(expireTime)) {
                // 删除文件
                if (task.getFilePath() != null) {
                    try {
                        Files.deleteIfExists(Paths.get(task.getFilePath()));
                    } catch (Exception e) {
                        logger.warn("删除过期文件失败：{}", task.getFilePath(), e);
                    }
                }
                logger.debug("清理过期任务：{}", entry.getKey());
                return true;
            }
            return false;
        });
    }
    
    /**
     * 获取导出目录
     */
    public static String getExportDir() {
        return EXPORT_DIR;
    }
}
