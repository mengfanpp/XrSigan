package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.EntityNotFoundException;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.config.ConditionalOnWorkflowEnabled;
import com.appsbj.starter.user.entity.Role;
import com.appsbj.starter.user.entity.User;
import com.appsbj.starter.user.service.PermissionService;
import com.appsbj.starter.user.service.RoleService;
import com.appsbj.starter.user.service.UserService;
import com.appsbj.starter.workflow.entity.ApprovalNode;
import com.appsbj.starter.workflow.entity.ApprovalProcess;
import com.appsbj.starter.workflow.service.ApprovalProcessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@ConditionalOnWorkflowEnabled
@RestController
@RequestMapping("/api/v1/admin/processes")
public class AdminProcessController {

    @Autowired private ApprovalProcessService processService;
    @Autowired private UserService userService;
    @Autowired private RoleService roleService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String processKey) {
        AdminApiSupport.require(permissionService, "processes", "list");

        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ApprovalProcess> result;

        if (keyword != null && !keyword.isBlank()) {
            result = processService.searchProcesses(keyword.trim(), pageable);
            if (processKey != null && !processKey.isBlank()) {
                String key = processKey.trim();
                List<ApprovalProcess> filtered = result.getContent().stream()
                        .filter(p -> key.equals(p.getProcessKey()))
                        .collect(Collectors.toList());
                result = new PageImpl<>(filtered, pageable, filtered.size());
            }
        } else if (processKey != null && !processKey.isBlank()) {
            List<ApprovalProcess> list = processService.findByProcessKey(processKey.trim());
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), list.size());
            List<ApprovalProcess> paged = start < list.size() ? list.subList(start, end) : List.of();
            result = new PageImpl<>(paged, pageable, list.size());
        } else {
            result = processService.findAll(pageable);
        }

        result.forEach(p -> Hibernate.initialize(p.getNodes()));
        return ResponseEntity.ok(ApiResponse.success("获取成功", result.map(this::toListDto)));
    }

    @GetMapping("/meta")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "processes", "list");
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("users", userService.findAll().stream().map(this::toUserOption).collect(Collectors.toList()));
        meta.put("roles", roleService.findAll().stream().map(this::toRoleOption).collect(Collectors.toList()));
        meta.put("nodeTypes", List.of(
                Map.of("value", "APPROVAL", "label", "审批节点"),
                Map.of("value", "COMPLETION", "label", "完成节点")));
        meta.put("approverTypes", List.of(
                Map.of("value", "USER", "label", "用户"),
                Map.of("value", "ROLE", "label", "角色"),
                Map.of("value", "DEPARTMENT", "label", "部门")));
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> detail(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "processes", "read");
        ApprovalProcess process = processService.findByIdOptional(id.toString()).orElse(null);
        if (process == null) {
            return ResponseEntity.ok(ApiResponse.error("流程不存在"));
        }
        Hibernate.initialize(process.getNodes());
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDetailDto(process)));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@Valid @RequestBody ProcessFormRequest request) {
        AdminApiSupport.require(permissionService, "processes", "create");
        try {
            if (processService.existsByName(request.name())) {
                throw ValidationException.format("流程名称已存在");
            }
            ApprovalProcess process = new ApprovalProcess();
            applyForm(process, request);
            ApprovalProcess saved = processService.save(process);
            Hibernate.initialize(saved.getNodes());
            return ResponseEntity.ok(ApiResponse.success("创建成功", toDetailDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> update(
            @PathVariable UUID id, @Valid @RequestBody ProcessFormRequest request) {
        AdminApiSupport.require(permissionService, "processes", "update");
        try {
            ApprovalProcess existing = processService.findById(id);
            if (existing == null) {
                throw EntityNotFoundException.format("流程不存在，ID: {}", id);
            }
            if (processService.existsByNameAndIdNot(request.name(), id.toString())) {
                throw ValidationException.format("流程名称已存在");
            }
            Hibernate.initialize(existing.getNodes());
            applyForm(existing, request);
            ApprovalProcess saved = processService.save(existing);
            Hibernate.initialize(saved.getNodes());
            return ResponseEntity.ok(ApiResponse.success("更新成功", toDetailDto(saved)));
        } catch (ValidationException | EntityNotFoundException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "processes", "delete");
        try {
            processService.deleteById(id);
            return ResponseEntity.ok(ApiResponse.success("删除成功", null));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    @PostMapping("/{id}/toggle-status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> toggleStatus(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "processes", "status");
        try {
            ApprovalProcess process = processService.toggleStatus(id);
            if (process == null) {
                return ResponseEntity.ok(ApiResponse.error("流程不存在"));
            }
            String text = Boolean.TRUE.equals(process.getIsActive()) ? "启用" : "停用";
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", process.getId());
            data.put("isActive", process.getIsActive());
            return ResponseEntity.ok(ApiResponse.success("流程已" + text, data));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error("状态更新失败：" + e.getMessage()));
        }
    }

    private void applyForm(ApprovalProcess process, ProcessFormRequest request) {
        process.setName(request.name().trim());
        process.setProcessKey(request.processKey().trim());
        process.setDescription(blankToNull(request.description()));
        process.getNodes().clear();
        List<NodeFormRequest> nodes = request.nodes() != null ? request.nodes() : List.of();
        int order = 1;
        for (NodeFormRequest n : nodes) {
            ApprovalNode node = new ApprovalNode();
            if (n.id() != null && !n.id().isBlank()) {
                try {
                    node.setId(UUID.fromString(n.id()));
                } catch (IllegalArgumentException ignored) {
                    // 新节点
                }
            }
            node.setNodeName(n.nodeName().trim());
            node.setNodeOrder(order++);
            node.setNodeType(ApprovalNode.NodeType.valueOf(n.nodeType()));
            node.setApproverType(ApprovalNode.ApproverType.valueOf(n.approverType()));
            node.setApproverId(parseUuid(n.approverId()));
            node.setIsRequired(n.isRequired() == null || n.isRequired());
            process.addNode(node);
        }
    }

    private Map<String, Object> toListDto(ApprovalProcess p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("description", p.getDescription());
        m.put("processKey", p.getProcessKey());
        m.put("isActive", p.getIsActive());
        m.put("nodeCount", p.getNodes() != null ? p.getNodes().size() : 0);
        m.put("createdAt", p.getCreatedAt());
        m.put("updatedAt", p.getUpdatedAt());
        return m;
    }

    private Map<String, Object> toDetailDto(ApprovalProcess p) {
        Map<String, Object> m = toListDto(p);
        List<Map<String, Object>> nodes = p.getSortedNodes().stream().map(n -> {
            Map<String, Object> nm = new LinkedHashMap<>();
            nm.put("id", n.getId());
            nm.put("nodeName", n.getNodeName());
            nm.put("nodeOrder", n.getNodeOrder());
            nm.put("nodeType", n.getNodeType() != null ? n.getNodeType().name() : null);
            nm.put("approverType", n.getApproverType() != null ? n.getApproverType().name() : null);
            nm.put("approverId", n.getApproverId());
            nm.put("isRequired", n.getIsRequired());
            return nm;
        }).collect(Collectors.toList());
        m.put("nodes", nodes);
        return m;
    }

    private Map<String, Object> toUserOption(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        String label = (u.getRealName() != null && !u.getRealName().isBlank()) ? u.getRealName() : u.getUsername();
        m.put("label", label + " (" + u.getUsername() + ")");
        m.put("username", u.getUsername());
        return m;
    }

    private Map<String, Object> toRoleOption(Role r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("label", r.getName());
        m.put("name", r.getName());
        return m;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public record ProcessFormRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 100) String processKey,
            @Size(max = 500) String description,
            List<NodeFormRequest> nodes
    ) {}

    public record NodeFormRequest(
            String id,
            @NotBlank @Size(max = 100) String nodeName,
            Integer nodeOrder,
            @NotBlank String nodeType,
            @NotBlank String approverType,
            String approverId,
            Boolean isRequired
    ) {}
}
