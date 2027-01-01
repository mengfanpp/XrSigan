package com.appsbj.sigan.controller.api.admin;

import com.appsbj.sigan.ai.entity.AiKnowledgeFile;
import com.appsbj.sigan.ai.entity.AiKnowledgeLibrary;
import com.appsbj.sigan.ai.service.AiKnowledgeIndexer;
import com.appsbj.sigan.ai.service.AiKnowledgeSourceService;
import com.appsbj.sigan.ai.service.AiKnowledgeTagUtils;
import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.dto.admin.AdminAiKnowledgeDirsForm;
import com.appsbj.sigan.dto.admin.AdminAiKnowledgeLibraryForm;
import com.appsbj.sigan.dto.admin.AdminAiKnowledgeUrlForm;
import com.appsbj.sigan.user.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AI 知识库：分库 / 目录 / 多格式上传 / 标签 / 重建索引。
 */
@RestController
@RequestMapping("/api/v1/admin/ai/knowledge")
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@ConditionalOnProperty(name = "app.ai.rag.enabled", havingValue = "true", matchIfMissing = true)
public class AdminAiKnowledgeController {

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private AiKnowledgeIndexer knowledgeIndexer;

    @Autowired
    private AiKnowledgeSourceService sourceService;

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> status() {
        AdminApiSupport.requireAny(permissionService, new String[]{"ai", "chat"}, new String[]{"ai", "knowledge"});
        return ResponseEntity.ok(ApiResponse.success("ok", toStatus(knowledgeIndexer.status())));
    }

    @PostMapping("/reindex")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reindex(
            @RequestParam(required = false) UUID libraryId) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            AiKnowledgeIndexer.IndexResult result = knowledgeIndexer.reindex(libraryId);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("documentCount", result.documentCount());
            data.put("chunkCount", result.chunkCount());
            data.put("storePath", result.storePath());
            data.put("skippedReuse", result.skippedReuse());
            data.put("libraryId", result.libraryId() != null ? result.libraryId().toString() : null);
            data.put("scope", result.libraryId() != null ? "library" : "all");
            String scopeLabel = result.libraryId() != null ? "当前知识库" : "全部知识库";
            String msg = result.documentCount() == 0
                    ? "未找到可索引文档（" + scopeLabel + "）"
                    : "已重建" + scopeLabel + "：" + result.documentCount() + " 篇 → " + result.chunkCount() + " 块";
            return ResponseEntity.ok(ApiResponse.success(msg, data));
        } catch (ResponseStatusException e) {
            String reason = e.getReason() != null ? e.getReason() : e.getMessage();
            HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
            if (status == null) {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            return ResponseEntity.status(status).body(ApiResponse.error(
                    reason != null && !reason.isBlank() ? reason : "知识库重建失败"));
        } catch (Exception e) {
            String reason = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("知识库重建失败：" + reason));
        }
    }

    @GetMapping("/libraries")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listLibraries() {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AiKnowledgeLibrary lib : sourceService.listLibraries()) {
            rows.add(sourceService.toLibraryDto(lib));
        }
        return ResponseEntity.ok(ApiResponse.success("ok", rows));
    }

    @PostMapping("/libraries")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createLibrary(@RequestBody AdminAiKnowledgeLibraryForm form) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            AiKnowledgeLibrary created = sourceService.createLibrary(
                    form != null ? form.getCode() : null,
                    form != null ? form.getName() : null,
                    form != null ? form.getDescription() : null);
            return ResponseEntity.ok(ApiResponse.success("已创建知识库", sourceService.toLibraryDto(created)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/libraries/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateLibrary(
            @PathVariable UUID id,
            @RequestBody AdminAiKnowledgeLibraryForm form) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            AiKnowledgeLibrary updated = sourceService.updateLibrary(
                    id,
                    form != null ? form.getName() : null,
                    form != null ? form.getDescription() : null);
            return ResponseEntity.ok(ApiResponse.success("已更新", sourceService.toLibraryDto(updated)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/libraries/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteLibrary(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            sourceService.deleteLibrary(id);
            knowledgeIndexer.removeLibraryStore(id);
            return ResponseEntity.ok(ApiResponse.success("已删除", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/libraries/{id}/dirs")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLibraryDirs(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            return ResponseEntity.ok(ApiResponse.success("ok", sourceService.buildDirsForm(id)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/libraries/{id}/dirs")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveLibraryDirs(
            @PathVariable UUID id,
            @RequestBody AdminAiKnowledgeDirsForm form) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            Map<String, Object> saved = sourceService.saveDirs(id, form != null ? form.getDirs() : List.of());
            // 目录变更体量大，默认走手动确认（除非用户把 auto-reindex 阈值调得很高）
            applyReindexTrigger(saved, id, Long.MAX_VALUE / 4);
            String msg = Boolean.TRUE.equals(saved.get("reindexStarted"))
                    ? "目录已保存，正在后台重建当前知识库索引"
                    : "目录已保存，请重建知识库索引";
            return ResponseEntity.ok(ApiResponse.success(msg, saved));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /** 兼容：默认库目录 */
    @GetMapping("/dirs")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDirs() {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        return ResponseEntity.ok(ApiResponse.success("ok", sourceService.buildDirsForm()));
    }

    @PutMapping("/dirs")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveDirs(@RequestBody AdminAiKnowledgeDirsForm form) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            Map<String, Object> saved = sourceService.saveDirs(form != null ? form.getDirs() : List.of());
            UUID libraryId = parseUuid(saved.get("libraryId"));
            applyReindexTrigger(saved, libraryId, Long.MAX_VALUE / 4);
            String msg = Boolean.TRUE.equals(saved.get("reindexStarted"))
                    ? "目录已保存，正在后台重建当前知识库索引"
                    : "目录已保存，请重建知识库索引";
            return ResponseEntity.ok(ApiResponse.success(msg, saved));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/files")
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> listFiles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UUID libraryId,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false, defaultValue = "all") String origin) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        Page<Map<String, Object>> result = sourceService
                .searchFiles(libraryId, keyword, tag, origin,
                        PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(AdminAiKnowledgeController::toFileDto);
        return ResponseEntity.ok(ApiResponse.success("ok", result));
    }

    @PostMapping(value = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, Object>>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) UUID libraryId,
            @RequestParam(required = false) String tags) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            AiKnowledgeFile saved = sourceService.upload(file, AdminApiSupport.currentUsername(), libraryId, tags);
            Map<String, Object> data = toFileDto(saved);
            long size = Math.max(0L, saved.getSizeBytes());
            applyReindexTrigger(data, saved.getLibraryId(), size);
            String msg = Boolean.TRUE.equals(data.get("reindexStarted"))
                    ? "已上传，正在后台重建当前知识库索引"
                    : "已上传，请重建知识库索引";
            return ResponseEntity.ok(ApiResponse.success(msg, data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("上传失败：" + e.getMessage()));
        }
    }

    @PostMapping(value = "/files/from-url", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<Map<String, Object>>> ingestFromUrl(
            @RequestBody AdminAiKnowledgeUrlForm form) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            AiKnowledgeSourceService.UrlIngestResult ingested = sourceService.ingestFromUrl(
                    form != null ? form.getUrl() : null,
                    AdminApiSupport.currentUsername(),
                    form != null ? form.getLibraryId() : null,
                    form != null ? form.getTags() : null);
            Map<String, Object> data = toFileDto(ingested.file());
            long size = Math.max(0L, ingested.file().getSizeBytes());
            applyReindexTrigger(data, ingested.file().getLibraryId(), size);
            data.put("spaFallback", ingested.spaFallback());
            String base = ingested.spaFallback()
                    ? "已抓取入库（SPA 页面，已用标题/摘要入库）"
                    : "已抓取入库";
            String msg = Boolean.TRUE.equals(data.get("reindexStarted"))
                    ? base + "，正在后台重建当前知识库索引"
                    : base + "，请重建知识库索引";
            return ResponseEntity.ok(ApiResponse.success(msg, data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("抓取失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/files/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> delete(@PathVariable UUID id) {
        AdminApiSupport.require(permissionService, "ai", "knowledge");
        try {
            UUID libraryId = sourceService.deleteFile(id);
            Map<String, Object> data = new LinkedHashMap<>();
            applyReindexTrigger(data, libraryId, 0L);
            String msg = Boolean.TRUE.equals(data.get("reindexStarted"))
                    ? "已删除，正在后台重建当前知识库索引"
                    : "已删除，请重建知识库索引";
            return ResponseEntity.ok(ApiResponse.success(msg, data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    private void applyReindexTrigger(Map<String, Object> data, UUID libraryId, long changedBytes) {
        AiKnowledgeIndexer.AutoReindexTrigger trigger = knowledgeIndexer.triggerAutoReindex(libraryId, changedBytes);
        data.put("needsReindex", trigger.needsPrompt());
        data.put("reindexStarted", trigger.started());
        data.put("autoReindexMode", trigger.mode());
        if (trigger.libraryId() != null) {
            data.put("reindexLibraryId", trigger.libraryId().toString());
        }
    }

    private static UUID parseUuid(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            return UUID.fromString(String.valueOf(raw));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Map<String, Object> toStatus(AiKnowledgeIndexer.KnowledgeStatus status) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("indexing", status.indexing());
        data.put("indexingLibraryId", status.indexingLibraryId());
        data.put("storeFileExists", status.storeFileExists());
        data.put("storePath", status.storePath());
        data.put("lastIndexedAt", status.lastIndexedAt());
        data.put("lastDocumentCount", status.lastDocumentCount());
        data.put("lastChunkCount", status.lastChunkCount());
        data.put("lastError", status.lastError());
        data.put("extraDirs", status.extraDirs());
        data.put("uploadDir", status.uploadDir());
        data.put("uploadedFileCount", status.uploadedFileCount());
        data.put("libraryCount", status.libraryCount());
        data.put("autoReindexMode", status.autoReindexMode());
        data.put("indexingChunkDone", status.indexingChunkDone());
        data.put("indexingChunkTotal", status.indexingChunkTotal());
        return data;
    }

    private static Map<String, Object> toFileDto(AiKnowledgeFile file) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", file.getId().toString());
        data.put("libraryId", file.getLibraryId() != null ? file.getLibraryId().toString() : null);
        data.put("originalName", file.getOriginalName());
        data.put("storedName", file.getStoredName());
        data.put("fileExt", file.getFileExt());
        data.put("contentType", file.getContentType());
        data.put("sizeBytes", file.getSizeBytes());
        data.put("uploadedBy", file.getUploadedBy());
        data.put("tags", AiKnowledgeTagUtils.parseTags(file.getTags()));
        data.put("sourceUrl", file.getSourceUrl());
        data.put("origin", StringUtils.hasText(file.getSourceUrl()) ? "url" : "upload");
        data.put("createdAt", file.getCreatedAt());
        return data;
    }
}
