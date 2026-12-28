package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.config.PermissionConfig;
import com.appsbj.starter.dto.ExportTaskDto;
import com.appsbj.starter.dto.admin.AdminOperationLogDto;
import com.appsbj.starter.service.ExportTaskService;
import com.appsbj.starter.service.OperationLogExportService;
import com.appsbj.starter.system.entity.OperationLog;
import com.appsbj.starter.system.service.OperationLogService;
import com.appsbj.starter.user.entity.User;
import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.user.service.UserService;
import com.appsbj.starter.util.core.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/operation-logs")
public class AdminOperationLogController {

    private static final Logger logger = LoggerFactory.getLogger(AdminOperationLogController.class);

    @Autowired private OperationLogService operationLogService;
    @Autowired private UserService userService;
    @Autowired private PermissionService permissionService;
    @Autowired private PermissionConfig permissionConfig;
    @Autowired private OperationLogExportService exportService;
    @Autowired private ExportTaskService exportTaskService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminOperationLogDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String operatorKeyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        AdminApiSupport.require(permissionService, "operation-logs", "list");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        LocalDateTime startTime = parseStart(startDate);
        LocalDateTime endTime = parseEnd(endDate);
        Page<OperationLog> logs = operationLogService.searchLogs(
                blankToNull(resourceType), blankToNull(operatorKeyword), startTime, endTime, pageable);

        Map<String, String> resourceTypeMap = permissionConfig.getResourceDisplayNames();
        Map<UUID, User> userMap = loadUsers(logs);
        return ResponseEntity.ok(ApiResponse.success("获取成功",
                logs.map(log -> toDto(log, userMap, resourceTypeMap))));
    }

    @GetMapping("/meta")
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "operation-logs", "list");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("resourceTypes", permissionConfig.getResourceDisplayNames());
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @PostMapping("/export")
    public ResponseEntity<ApiResponse<Map<String, Object>>> export(
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String operatorKeyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        AdminApiSupport.require(permissionService, "operation-logs", "list");
        try {
            ExportTaskDto task = exportTaskService.createTask();
            LocalDateTime startTime = parseStart(startDate);
            LocalDateTime endTime = parseEnd(endDate);
            Map<String, String> resourceTypeMap = permissionConfig.getResourceDisplayNames();
            exportService.exportToExcelAsync(
                    task.getTaskId(),
                    blankToNull(resourceType),
                    blankToNull(operatorKeyword),
                    startTime,
                    endTime,
                    new HashMap<>(),
                    resourceTypeMap);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("taskId", task.getTaskId().toString());
            data.put("status", task.getStatus());
            return ResponseEntity.ok(ApiResponse.success("导出任务已创建", data));
        } catch (Exception e) {
            logger.error("创建导出任务失败", e);
            return ResponseEntity.ok(ApiResponse.error("创建导出任务失败：" + e.getMessage()));
        }
    }

    @GetMapping("/export/{taskId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> exportStatus(@PathVariable String taskId) {
        AdminApiSupport.require(permissionService, "operation-logs", "list");
        try {
            ExportTaskDto task = exportTaskService.getTask(UUID.fromString(taskId));
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.error("导出任务不存在"));
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("taskId", task.getTaskId().toString());
            data.put("status", task.getStatus());
            data.put("fileName", task.getFileName());
            data.put("totalRecords", task.getTotalRecords());
            data.put("processedRecords", task.getProcessedRecords());
            data.put("errorMessage", task.getErrorMessage());
            if (task.getTotalRecords() != null && task.getTotalRecords() > 0) {
                double progress = (double) task.getProcessedRecords() / task.getTotalRecords() * 100;
                data.put("progress", Math.min(progress, 100));
            } else {
                data.put("progress", 0);
            }
            return ResponseEntity.ok(ApiResponse.success("获取成功", data));
        } catch (Exception e) {
            logger.error("查询导出任务失败", e);
            return ResponseEntity.ok(ApiResponse.error("查询失败：" + e.getMessage()));
        }
    }

    @GetMapping("/export/{taskId}/download")
    public ResponseEntity<Resource> downloadExport(@PathVariable String taskId) {
        AdminApiSupport.require(permissionService, "operation-logs", "list");
        try {
            ExportTaskDto task = exportTaskService.getTask(UUID.fromString(taskId));
            if (task == null || !"COMPLETED".equals(task.getStatus())) {
                return ResponseEntity.notFound().build();
            }
            Path filePath = Paths.get(task.getFilePath());
            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + FileUtil.encodeFileName(task.getFileName()) + "\"")
                    .body(new FileSystemResource(filePath));
        } catch (Exception e) {
            logger.error("下载导出文件失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    private Map<UUID, User> loadUsers(Page<OperationLog> logs) {
        if (!logs.hasContent()) {
            return Map.of();
        }
        Set<UUID> userIds = logs.getContent().stream()
                .map(OperationLog::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userService.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private AdminOperationLogDto toDto(OperationLog log, Map<UUID, User> userMap, Map<String, String> resourceTypeMap) {
        AdminOperationLogDto dto = new AdminOperationLogDto();
        dto.setId(log.getId());
        dto.setUserId(log.getUserId());
        dto.setOperation(log.getOperation());
        dto.setResourceType(log.getResourceType());
        String type = log.getResourceType();
        String label;
        if (type == null || type.isBlank()) {
            label = "—";
        } else if ("api".equals(type)) {
            label = "API（未识别模块）";
        } else {
            label = resourceTypeMap.getOrDefault(type, type);
        }
        dto.setResourceTypeLabel(label);
        dto.setResourceId(log.getResourceId());
        dto.setIpAddress(log.getIpAddress());
        dto.setDetails(log.getDetails());
        dto.setUserAgent(log.getUserAgent());
        dto.setCreatedAt(log.getCreatedAt());

        if (log.getUserId() != null) {
            User user = userMap.get(log.getUserId());
            if (user != null) {
                String name = user.getRealName();
                dto.setOperatorName(name != null && !name.isBlank() ? name : user.getUsername());
            } else {
                dto.setOperatorName("用户ID: " + log.getUserId());
            }
        } else {
            dto.setOperatorName("—");
        }
        return dto;
    }

    private static LocalDateTime parseStart(String startDate) {
        if (startDate == null || startDate.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(startDate.trim()).atStartOfDay();
        } catch (Exception e) {
            return null;
        }
    }

    private static LocalDateTime parseEnd(String endDate) {
        if (endDate == null || endDate.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(endDate.trim()).atTime(LocalTime.MAX);
        } catch (Exception e) {
            return null;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
