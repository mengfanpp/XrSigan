package com.appsbj.starter.controller.portal;

import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 旧版 /portal/** 永久重定向到当前门户路径（根路径模式下兼容书签与外链）。
 */
@Controller
@ConditionalOnCmsEnabled
@ConditionalOnProperty(prefix = "app.portal", name = "serves-home", havingValue = "true")
@RequestMapping("/portal")
public class PortalLegacyRedirectController {

    @GetMapping(value = {"/", "", "/**"})
    public String redirectLegacy(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String target = uri.length() <= "/portal".length()
                ? "/"
                : uri.substring("/portal".length());
        if (target.isEmpty()) {
            target = "/";
        }
        String query = request.getQueryString();
        return "redirect:" + target + (query != null ? "?" + query : "");
    }
}
