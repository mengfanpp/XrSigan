package com.appsbj.starter.controller.api;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.system.entity.Region;
import com.appsbj.starter.system.service.RegionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序等匿名场景：行政区划省 / 市 / 县三级数据（只读）。
 */
@RestController
@RequestMapping("/api/v1/regions")
public class RegionPublicController {

    @Autowired
    private RegionService regionService;

    @GetMapping("/provinces")
    public ResponseEntity<ApiResponse<List<Region>>> provinces() {
        return ResponseEntity.ok(ApiResponse.success("ok", regionService.listProvinces()));
    }

    @GetMapping("/cities")
    public ResponseEntity<ApiResponse<List<Region>>> cities(@RequestParam String provinceCode) {
        return ResponseEntity.ok(ApiResponse.success("ok", regionService.listCitiesByProvinceCode(provinceCode)));
    }

    @GetMapping("/districts")
    public ResponseEntity<ApiResponse<List<Region>>> districts(@RequestParam String cityCode) {
        return ResponseEntity.ok(ApiResponse.success("ok", regionService.listDistrictsForCity(cityCode)));
    }
}
