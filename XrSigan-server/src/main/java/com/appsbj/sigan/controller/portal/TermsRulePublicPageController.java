package com.appsbj.sigan.controller.portal;

import com.appsbj.sigan.system.dto.TermsRuleView;
import com.appsbj.sigan.system.service.TermsRuleService;
import com.appsbj.sigan.web.HtmlSanitize;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 条款公开页：/terms-rules/{slug}，无需登录。
 */
@Controller
public class TermsRulePublicPageController {

    @Autowired
    private TermsRuleService termsRuleService;

    @GetMapping("/terms-rules/{slug}")
    public String page(@PathVariable String slug, Model model, HttpServletResponse response) {
        return termsRuleService.findPublicBySlug(slug)
                .map(view -> {
                    model.addAttribute("termsRule", new TermsRuleView(
                            view.id(),
                            view.slug(),
                            view.title(),
                            HtmlSanitize.content(view.content()),
                            view.sortOrder(),
                            view.updatedAt()));
                    return "public/terms-rule";
                })
                .orElseGet(() -> {
                    response.setStatus(HttpStatus.NOT_FOUND.value());
                    model.addAttribute("slug", slug);
                    return "public/terms-rule-not-found";
                });
    }
}
