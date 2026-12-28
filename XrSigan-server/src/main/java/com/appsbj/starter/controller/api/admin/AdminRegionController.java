package com.appsbj.starter.controller.api.admin;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.dto.admin.AdminRegionDto;
import com.appsbj.starter.system.entity.Region;
import com.appsbj.starter.system.service.RegionService;
import com.appsbj.starter.user.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/regions")
public class AdminRegionController {

    @Autowired private RegionService regionService;
    @Autowired private PermissionService permissionService;

    @GetMapping("/provinces")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<AdminRegionDto>>> provinces() {
        AdminApiSupport.require(permissionService, "regions", "list");
        List<AdminRegionDto> result = regionService.listProvinces().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", result));
    }

    @GetMapping("/cities")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<AdminRegionDto>>> cities(@RequestParam String provinceCode) {
        AdminApiSupport.require(permissionService, "regions", "list");
        List<AdminRegionDto> result = regionService.listCitiesByProvinceCode(provinceCode).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("获取成功", result));
    }

    @GetMapping("/districts")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Page<AdminRegionDto>>> districts(
            @RequestParam(required = false) String cityCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        AdminApiSupport.require(permissionService, "regions", "list");
        int cappedSize = Math.min(Math.max(size, 1), 200);
        Page<Region> districts = regionService.pageDistricts(
                cityCode,
                keyword,
                PageRequest.of(page, cappedSize, Sort.by("code").ascending()));
        return ResponseEntity.ok(ApiResponse.success("获取成功", districts.map(this::toDto)));
    }

    private AdminRegionDto toDto(Region region) {
        AdminRegionDto dto = new AdminRegionDto();
        dto.setId(region.getId());
        dto.setCode(region.getCode());
        dto.setName(region.getName());
        return dto;
    }
}
