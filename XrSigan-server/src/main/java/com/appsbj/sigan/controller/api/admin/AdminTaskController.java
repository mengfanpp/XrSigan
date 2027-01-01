package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.config.ConditionalOnWorkflowEnabled;
import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.service.PermissionService;
import com.appsbj.sigan.user.service.UserService;
import com.appsbj.sigan.workflow.entity.ApprovalNode;
import com.appsbj.sigan.workflow.entity.ApprovalRecord;
import com.appsbj.sigan.workflow.repository.ApprovalRecordRepository;
import com.appsbj.sigan.workflow.service.ApprovalProcessService;
import com.appsbj.sigan.workflow.service.WorkflowService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@ConditionalOnWorkflowEnabled
@RestController
@RequestMapping("/api/v1/admin/tasks")
public class AdminTaskController {

    @Autowired(required = false) private TaskService taskService;
    @Autowired(required = false) private RuntimeService runtimeService;
    @Autowired(required = false) private ApprovalRecordRepository approvalRecordRepository;
    @Autowired(required = false) private WorkflowService workflowService;
    @Autowired private UserService userService;
    @Autowired private ApprovalProcessService approvalProcessService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list(
            @RequestParam(defaultValue = "true") boolean mine,
            Authentication auth) {
        AdminApiSupport.require(permissionService, "tasks", "list");

        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin) {
            mine = true;
        }

        List<Task> tasks = Collections.emptyList();
        if (taskService != null) {
            if (mine && auth != null) {
                String username = auth.getName();
                Set<String> groups = auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .filter(a -> a.startsWith("ROLE_"))
                        .map(a -> a.substring(5))
                        .collect(Collectors.toSet());
                tasks = taskService.createTaskQuery()
                        .active()
                        .or()
                        .taskCandidateUser(username)
                        .taskCandidateGroupIn(groups.isEmpty() ? List.of("") : List.copyOf(groups))
                        .taskAssignee(username)
                        .endOr()
                        .orderByTaskCreateTime()
                        .desc()
                        .list();
            } else if (isAdmin) {
                tasks = taskService.createTaskQuery()
                        .active()
                        .orderByTaskCreateTime()
                        .desc()
                        .list();
            }
        }

        List<Map<String, Object>> rows = tasks.stream().map(this::toDto).collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("mine", mine);
        data.put("isAdmin", isAdmin);
        data.put("content", rows);
        data.put("totalElements", rows.size());
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @PostMapping("/{taskId}/approve")
    public ResponseEntity<ApiResponse<Void>> approve(
            @PathVariable String taskId,
            @RequestBody(required = false) TaskActionRequest body,
            Authentication auth) {
        AdminApiSupport.require(permissionService, "tasks", "approve");
        return handleDecision(taskId, true, body != null ? body.comment() : null, auth);
    }

    @PostMapping("/{taskId}/reject")
    public ResponseEntity<ApiResponse<Void>> reject(
            @PathVariable String taskId,
            @RequestBody(required = false) TaskActionRequest body,
            Authentication auth) {
        AdminApiSupport.require(permissionService, "tasks", "reject");
        String comment = body != null ? body.comment() : null;
        if (comment == null || comment.isBlank()) {
            return ResponseEntity.ok(ApiResponse.error("拒绝时请填写意见"));
        }
        return handleDecision(taskId, false, comment, auth);
    }

    private ResponseEntity<ApiResponse<Void>> handleDecision(
            String taskId, boolean approved, String comment, Authentication auth) {
        if (taskService == null || workflowService == null) {
            return ResponseEntity.ok(ApiResponse.error("工作流服务未启用"));
        }
        try {
            Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
            if (task == null) {
                return ResponseEntity.ok(ApiResponse.error("任务不存在"));
            }
            String processInstanceId = task.getProcessInstanceId();
            User approver = auth != null ? userService.findByUsername(auth.getName()) : null;

            String businessType = null;
            String businessIdStr = null;
            if (runtimeService != null && processInstanceId != null) {
                Object businessTypeObj = runtimeService.getVariable(processInstanceId, "businessType");
                Object businessIdObj = runtimeService.getVariable(processInstanceId, "businessId");
                if (businessTypeObj != null) businessType = businessTypeObj.toString();
                if (businessIdObj != null) businessIdStr = businessIdObj.toString();
            }

            ApprovalNode matchedNode = approved && businessType != null
                    ? resolveCurrentNode(processInstanceId, businessType)
                    : null;
            String userId = auth != null ? auth.getName() : null;
            workflowService.approveTask(processInstanceId, userId, approved, comment);

            if (businessType != null && businessIdStr != null && approver != null
                    && approvalRecordRepository != null) {
                try {
                    UUID businessId = UUID.fromString(businessIdStr);
                    ApprovalRecord record = new ApprovalRecord();
                    record.setBusinessType(businessType);
                    record.setBusinessId(businessId);
                    record.setApproverId(approver.getId());
                    record.setProcessInstanceId(processInstanceId);
                    record.setComment(comment);

                    if (approved) {
                        record.setNode(matchedNode);
                    } else {
                        record.setApprovalStatus(ApprovalRecord.ApprovalStatus.REJECTED);
                        record.setApprovedAt(LocalDateTime.now());
                    }
                    approvalRecordRepository.save(record);
                } catch (Exception ignored) {
                    // 审计失败不阻断审批
                }
            }
            return ResponseEntity.ok(ApiResponse.success(approved ? "审批成功" : "已拒绝", null));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error((approved ? "审批" : "拒绝") + "失败：" + e.getMessage()));
        }
    }

    private ApprovalNode resolveCurrentNode(String processInstanceId, String businessType) {
        if (runtimeService == null) return null;
        Object currentNodeIdObj = runtimeService.getVariable(processInstanceId, "currentNodeId");
        if (currentNodeIdObj == null) return null;
        try {
            UUID currentNodeId = UUID.fromString(currentNodeIdObj.toString());
            return approvalProcessService.findByProcessKey(businessType).stream()
                    .flatMap(p -> p.getNodes().stream())
                    .filter(n -> currentNodeId.equals(n.getId()))
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> toDto(Task t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getName());
        m.put("createTime", t.getCreateTime());
        m.put("assignee", t.getAssignee());
        m.put("processInstanceId", t.getProcessInstanceId());
        m.put("processDefinitionId", t.getProcessDefinitionId());

        if (runtimeService != null && t.getProcessInstanceId() != null) {
            try {
                Object businessType = runtimeService.getVariable(t.getProcessInstanceId(), "businessType");
                Object businessId = runtimeService.getVariable(t.getProcessInstanceId(), "businessId");
                if (businessType != null) m.put("businessType", businessType.toString());
                if (businessId != null) m.put("businessId", businessId.toString());
            } catch (Exception ignored) {
                // 变量读取失败不影响列表
            }
        }
        return m;
    }

    public record TaskActionRequest(String comment) {}
}
