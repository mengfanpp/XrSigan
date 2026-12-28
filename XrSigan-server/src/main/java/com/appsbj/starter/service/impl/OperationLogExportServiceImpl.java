package com.appsbj.starter.service.impl;

import com.appsbj.starter.system.entity.OperationLog;
import com.appsbj.starter.user.entity.User;
import com.appsbj.starter.user.repository.UserRepository;
import com.appsbj.starter.service.ExportTaskService;
import com.appsbj.starter.service.OperationLogExportService;
import com.appsbj.starter.system.service.OperationLogService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 操作日志Excel导出服务实现类
 * 使用流式写入（SXSSFWorkbook）和分批查询，支持大数据量导出
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@Service
public class OperationLogExportServiceImpl implements OperationLogExportService {
    
    private static final Logger logger = LoggerFactory.getLogger(OperationLogExportServiceImpl.class);
    
    private static final int BATCH_SIZE = 1000; // 每批查询1000条记录
    private static final int MAX_MEMORY_ROWS = 100; // SXSSFWorkbook内存中保留的行数
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ExportTaskService exportTaskService;
    
    @Autowired
    private OperationLogService operationLogService;
    
    @Override
    @Async
    public void exportToExcelAsync(UUID taskId, String resourceType, String operatorKeyword,
                                  LocalDateTime startTime, LocalDateTime endTime,
                                  Map<UUID, User> userMap,
                                  Map<String, String> resourceTypeMap) {
        logger.info("开始导出操作日志到Excel，任务ID：{}", taskId);
        
        SXSSFWorkbook workbook = null;
        FileOutputStream fileOut = null;
        String filePath = null;
        
        try {
            // 创建临时文件
            String fileName = "操作日志_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
            filePath = ExportTaskServiceImpl.getExportDir() + java.io.File.separator + taskId.toString() + "_" + fileName;
            
            // 创建流式工作簿（内存中只保留100行，其他写入磁盘）
            workbook = new SXSSFWorkbook(MAX_MEMORY_ROWS);
            Sheet sheet = workbook.createSheet("操作日志");
            
            // 创建样式
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dateStyle = createDateStyle(workbook);
            
            // 创建表头
            createHeaderRow(sheet, headerStyle);
            
            // 分批查询和写入数据
            int page = 0;
            long totalProcessed = 0;
            long totalRecords = 0;
            
            // 先统计总数（用于显示进度）
            Page<OperationLog> firstPage = operationLogService.searchLogs(
                resourceType, operatorKeyword, startTime, endTime, PageRequest.of(0, 1));
            totalRecords = firstPage.getTotalElements();
            exportTaskService.updateTaskProgress(taskId, 0L);
            exportTaskService.getTask(taskId).setTotalRecords(totalRecords);
            
            // 限制最大导出数量（避免系统负载过高）
            long maxExportRecords = 100000L; // 最多导出10万条
            if (totalRecords > maxExportRecords) {
                logger.warn("导出记录数过多（{}），限制为{}条", totalRecords, maxExportRecords);
                totalRecords = maxExportRecords;
            }
            
            // 分批查询和写入
            while (totalProcessed < totalRecords) {
                Pageable pageable = PageRequest.of(page, BATCH_SIZE);
                Page<OperationLog> logPage = operationLogService.searchLogs(
                    resourceType, operatorKeyword, startTime, endTime, pageable);
                
                if (!logPage.hasContent()) {
                    break;
                }
                
                // 批量加载用户信息
                Map<UUID, User> batchUserMap = loadUsersForBatch(logPage.getContent(), userMap);
                
                // 写入数据行
                int rowNum = (int) totalProcessed + 1; // 跳过表头
                for (OperationLog log : logPage.getContent()) {
                    if (totalProcessed >= maxExportRecords) {
                        break;
                    }
                    
                    createDataRow(sheet, log, rowNum++, dateStyle, batchUserMap, resourceTypeMap);
                    totalProcessed++;
                    
                    // 每1000条更新一次进度
                    if (totalProcessed % 1000 == 0) {
                        exportTaskService.updateTaskProgress(taskId, totalProcessed);
                    }
                }
                
                page++;
                
                // 如果当前页数据不足一批，说明已查询完
                if (logPage.getContent().size() < BATCH_SIZE) {
                    break;
                }
            }
            
            // 自动调整列宽
            autoSizeColumns(sheet);
            
            // 写入文件
            fileOut = new FileOutputStream(filePath);
            workbook.write(fileOut);
            fileOut.flush();
            
            // 完成任务
            exportTaskService.completeTask(taskId, filePath, fileName, totalProcessed);
            
            logger.info("操作日志导出完成，任务ID：{}，记录数：{}", taskId, totalProcessed);
            
        } catch (Exception e) {
            logger.error("导出操作日志失败，任务ID：{}", taskId, e);
            exportTaskService.failTask(taskId, e.getMessage());
            
            // 删除失败的文件
            if (filePath != null) {
                try {
                    Files.deleteIfExists(Paths.get(filePath));
                } catch (IOException ioException) {
                    logger.warn("删除失败文件失败：{}", filePath, ioException);
                }
            }
        } finally {
            // 关闭资源
            try {
                if (fileOut != null) {
                    fileOut.close();
                }
                if (workbook != null) {
                    workbook.dispose(); // 删除临时文件
                    workbook.close();
                }
            } catch (IOException e) {
                logger.warn("关闭资源失败", e);
            }
        }
    }
    
    /**
     * 创建表头样式
     */
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
    
    /**
     * 创建日期样式
     */
    private CellStyle createDateStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("yyyy-mm-dd hh:mm:ss"));
        return style;
    }
    
    /**
     * 创建表头行
     */
    private void createHeaderRow(Sheet sheet, CellStyle headerStyle) {
        Row headerRow = sheet.createRow(0);
        String[] headers = {"操作时间", "操作人", "操作", "资源类型", "资源ID", "IP地址"};
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
    }
    
    /**
     * 创建数据行
     */
    private void createDataRow(Sheet sheet, OperationLog log, int rowNum, CellStyle dateStyle,
                               Map<UUID, User> userMap, Map<String, String> resourceTypeMap) {
        Row row = sheet.createRow(rowNum);
        
        // 操作时间
        Cell cell0 = row.createCell(0);
        if (log.getCreatedAt() != null) {
            cell0.setCellValue(log.getCreatedAt());
            cell0.setCellStyle(dateStyle);
        }
        
        // 操作人
        Cell cell1 = row.createCell(1);
        if (log.getUserId() != null && userMap.containsKey(log.getUserId())) {
            User user = userMap.get(log.getUserId());
            cell1.setCellValue(user.getRealName() != null && !user.getRealName().isEmpty() 
                ? user.getRealName() : user.getUsername());
        } else if (log.getUserId() != null) {
            cell1.setCellValue("用户ID: " + log.getUserId());
        } else {
            cell1.setCellValue("-");
        }
        
        // 操作
        Cell cell2 = row.createCell(2);
        cell2.setCellValue(log.getOperation() != null ? log.getOperation() : "-");
        
        // 资源类型
        Cell cell3 = row.createCell(3);
        String resourceTypeDisplay = resourceTypeMap != null && log.getResourceType() != null
            && resourceTypeMap.containsKey(log.getResourceType())
            ? resourceTypeMap.get(log.getResourceType())
            : (log.getResourceType() != null ? log.getResourceType() : "-");
        cell3.setCellValue(resourceTypeDisplay);
        
        // 资源ID
        Cell cell4 = row.createCell(4);
        cell4.setCellValue(log.getResourceId() != null ? log.getResourceId().toString() : "-");
        
        // IP地址
        Cell cell5 = row.createCell(5);
        cell5.setCellValue(log.getIpAddress() != null ? log.getIpAddress() : "-");
    }
    
    /**
     * 批量加载用户信息
     */
    private Map<UUID, User> loadUsersForBatch(List<OperationLog> logs, Map<UUID, User> existingUserMap) {
        Map<UUID, User> batchUserMap = new HashMap<>(existingUserMap);
        
        Set<UUID> userIdsToLoad = new HashSet<>();
        for (OperationLog log : logs) {
            if (log.getUserId() != null && !batchUserMap.containsKey(log.getUserId())) {
                userIdsToLoad.add(log.getUserId());
            }
        }
        
        if (!userIdsToLoad.isEmpty()) {
            // 批量查询用户，避免N+1查询问题
            List<User> users = userRepository.findAllById(userIdsToLoad);
            users.forEach(user -> batchUserMap.put(user.getId(), user));
        }
        
        return batchUserMap;
    }
    
    /**
     * 自动调整列宽
     */
    private void autoSizeColumns(Sheet sheet) {
        Row headerRow = sheet.getRow(0);
        if (headerRow != null) {
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                sheet.autoSizeColumn(i);
                // 设置最大列宽，避免过宽
                int columnWidth = sheet.getColumnWidth(i);
                if (columnWidth > 15000) {
                    sheet.setColumnWidth(i, 15000);
                }
            }
        }
    }
}
