package com.appsbj.starter.controller.api;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.system.dto.TermsRuleView;
import com.appsbj.starter.system.service.TermsRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/terms-rules")
public class TermsRulePublicController {

    @Autowired
    private TermsRuleService termsRuleService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<TermsRuleView>>> list() {
        return ResponseEntity.ok(ApiResponse.success("ok", termsRuleService.listPublic()));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ApiResponse<TermsRuleView>> detailBySlug(@PathVariable String slug) {
        TermsRuleView view = termsRuleService.findPublicBySlug(slug)
                .orElseThrow(() -> ValidationException.format("条款与规则不存在"));
        return ResponseEntity.ok(ApiResponse.success("ok", view));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TermsRuleView>> detail(@PathVariable UUID id) {
        TermsRuleView view = termsRuleService.findPublicById(id)
                .orElseThrow(() -> ValidationException.format("条款与规则不存在"));
        return ResponseEntity.ok(ApiResponse.success("ok", view));
    }
}
