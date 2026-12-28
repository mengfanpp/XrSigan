package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.dto.admin.AdminTagDto;
import com.appsbj.starter.dto.admin.AdminTagFormRequest;
import com.appsbj.starter.system.entity.Tag;
import com.appsbj.starter.system.service.TagService;
import com.appsbj.starter.user.service.PermissionService;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/tags")
public class AdminTagController {

    private static final Logger logger = LoggerFactory.getLogger(AdminTagController.class);

    @Autowired private TagService tagService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Page<AdminTagDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tagType) {
        AdminApiSupport.require(permissionService, "tags", "list");

        Pageable pageable = PageRequest.of(page, size);
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        boolean hasTagType = tagType != null && !tagType.isBlank();

        Page<Tag> tags;
        if (hasKeyword || hasTagType) {
            List<Tag> candidates = hasTagType && !hasKeyword
                    ? tagService.findByTagType(tagType.trim())
                    : tagService.findAll();

            String kw = hasKeyword ? keyword.trim().toLowerCase() : null;
            String typeFilter = hasTagType ? tagType.trim() : null;

            List<Tag> filtered = candidates.stream()
                    .filter(t -> {
                        boolean matchType = typeFilter == null || typeFilter.equals(t.getTagType());
                        if (!matchType) {
                            return false;
                        }
                        if (kw == null) {
                            return true;
                        }
                        return (t.getName() != null && t.getName().toLowerCase().contains(kw))
                                || (t.getDescription() != null && t.getDescription().toLowerCase().contains(kw));
                    })
                    .sorted(Comparator
                            .comparing((Tag t) -> t.getIdx() != null ? t.getIdx() : 0)
                            .thenComparing(Tag::getName, Comparator.nullsLast(String::compareTo)))
                    .collect(Collectors.toList());

            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), filtered.size());
            List<Tag> paged = start < filtered.size() ? filtered.subList(start, end) : List.of();
            tags = new PageImpl<>(paged, pageable, filtered.size());
        } else {
            tags = tagService.findAll(pageable);
        }

        tags.forEach(t -> Hibernate.initialize(t.getParent()));
        return ResponseEntity.ok(ApiResponse.success("获取成功", tags.map(this::toDto)));
    }

    @GetMapping("/meta")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Object>>> meta() {
        AdminApiSupport.require(permissionService, "tags", "list");

        List<Tag> all = tagService.findAll();
        List<String> tagTypes = all.stream()
                .map(Tag::getTagType)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        List<Map<String, Object>> parentOptions = all.stream()
                .sorted(Comparator
                        .comparing((Tag t) -> t.getTagType() != null ? t.getTagType() : "")
                        .thenComparing(Tag::getName, Comparator.nullsLast(String::compareTo)))
                .map(t -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", t.getId().toString());
                    item.put("name", t.getName());
                    item.put("tagType", t.getTagType());
                    item.put("label", t.getName() + " (" + t.getTagType() + ")");
                    return item;
                })
                .collect(Collectors.toList());

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("tagTypes", tagTypes);
        meta.put("parentOptions", parentOptions);
        return ResponseEntity.ok(ApiResponse.success("获取成功", meta));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<AdminTagDto>> detail(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "tags", "read");

        Tag tag = tagService.findByIdOptional(id).orElse(null);
        if (tag == null) {
            return ResponseEntity.ok(ApiResponse.error("标签不存在"));
        }
        Hibernate.initialize(tag.getParent());
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDto(tag)));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<AdminTagDto>> create(@RequestBody AdminTagFormRequest form) {
        AdminApiSupport.require(permissionService, "tags", "create");
        try {
            Tag saved = saveTag(form, null);
            Hibernate.initialize(saved.getParent());
            return ResponseEntity.ok(ApiResponse.success("标签创建成功", toDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            logger.error("创建标签失败", e);
            return ResponseEntity.ok(ApiResponse.error("创建失败：" + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<AdminTagDto>> update(
            @PathVariable String id, @RequestBody AdminTagFormRequest form) {
        AdminApiSupport.require(permissionService, "tags", "update");
        try {
            UUID tagId = UUID.fromString(id);
            Tag saved = saveTag(form, tagId);
            Hibernate.initialize(saved.getParent());
            return ResponseEntity.ok(ApiResponse.success("标签更新成功", toDto(saved)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(ApiResponse.error("无效的标签ID"));
        } catch (Exception e) {
            logger.error("更新标签失败", e);
            return ResponseEntity.ok(ApiResponse.error("更新失败：" + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        AdminApiSupport.require(permissionService, "tags", "delete");
        try {
            UUID tagId = UUID.fromString(id);
            Tag tag = tagService.findById(tagId);
            if (tag == null) {
                return ResponseEntity.ok(ApiResponse.error("标签不存在"));
            }
            tagService.deleteById(tagId);
            return ResponseEntity.ok(ApiResponse.success("标签删除成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(ApiResponse.error("无效的标签ID"));
        } catch (Exception e) {
            logger.error("删除标签失败", e);
            return ResponseEntity.ok(ApiResponse.error("删除失败：" + e.getMessage()));
        }
    }

    private Tag saveTag(AdminTagFormRequest form, UUID id) {
        if (form.getName() == null || form.getName().isBlank()) {
            throw new ValidationException("标签名称不能为空");
        }
        if (form.getTagType() == null || form.getTagType().isBlank()) {
            throw new ValidationException("标签类型不能为空");
        }

        Tag tag;
        boolean creating = id == null;
        if (creating) {
            if (tagService.findByNameAndTagType(form.getName().trim(), form.getTagType().trim()) != null) {
                throw new ValidationException("该类型下标签名称已存在");
            }
            tag = new Tag();
        } else {
            Tag existing = tagService.findById(id);
            if (existing == null) {
                throw new ValidationException("标签不存在");
            }
            tag = existing;
            tag.setCreatedAt(existing.getCreatedAt());
            if (tagService.existsByNameAndTagTypeAndIdNot(
                    form.getName().trim(), form.getTagType().trim(), id.toString())) {
                throw new ValidationException("该类型下标签名称已存在");
            }
        }

        tag.setName(form.getName().trim());
        tag.setDescription(form.getDescription());
        tag.setTagType(form.getTagType().trim());
        tag.setIdx(form.getIdx() != null ? form.getIdx() : 0);

        if (form.getParentId() != null && !form.getParentId().isBlank()) {
            try {
                UUID parentId = UUID.fromString(form.getParentId().trim());
                if (!creating && parentId.equals(id)) {
                    throw new ValidationException("不能将自己设置为父标签");
                }
                Tag parent = tagService.findById(parentId);
                if (parent == null) {
                    throw new ValidationException("父标签不存在");
                }
                tag.setParent(parent);
            } catch (IllegalArgumentException e) {
                throw new ValidationException("父标签ID格式错误");
            }
        } else {
            tag.setParent(null);
        }

        return tagService.save(tag);
    }

    private AdminTagDto toDto(Tag tag) {
        AdminTagDto dto = new AdminTagDto();
        dto.setId(tag.getId());
        dto.setName(tag.getName());
        dto.setDescription(tag.getDescription());
        dto.setTagType(tag.getTagType());
        dto.setIdx(tag.getIdx());
        dto.setStatus(tag.getStatus());
        dto.setCreatedAt(tag.getCreatedAt());
        dto.setUpdatedAt(tag.getUpdatedAt());
        if (tag.getParent() != null) {
            dto.setParentId(tag.getParent().getId());
            dto.setParentName(tag.getParent().getName());
        }
        return dto;
    }
}
