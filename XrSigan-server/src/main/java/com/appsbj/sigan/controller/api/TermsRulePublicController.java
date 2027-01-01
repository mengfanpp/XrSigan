package com.appsbj.sigan.controller.api;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.system.dto.TermsRuleView;
import com.appsbj.sigan.system.service.TermsRuleService;
import com.appsbj.sigan.web.HtmlSanitize;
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
        return ResponseEntity.ok(ApiResponse.success("ok",
                termsRuleService.listPublic().stream().map(TermsRulePublicController::sanitize).toList()));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ApiResponse<TermsRuleView>> detailBySlug(@PathVariable String slug) {
        TermsRuleView view = termsRuleService.findPublicBySlug(slug)
                .orElseThrow(() -> ValidationException.format("条款与规则不存在"));
        return ResponseEntity.ok(ApiResponse.success("ok", sanitize(view)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TermsRuleView>> detail(@PathVariable UUID id) {
        TermsRuleView view = termsRuleService.findPublicById(id)
                .orElseThrow(() -> ValidationException.format("条款与规则不存在"));
        return ResponseEntity.ok(ApiResponse.success("ok", sanitize(view)));
    }

    private static TermsRuleView sanitize(TermsRuleView view) {
        return new TermsRuleView(
                view.id(),
                view.slug(),
                view.title(),
                HtmlSanitize.content(view.content()),
                view.sortOrder(),
                view.updatedAt());
    }
}
