package com.appsbj.sigan.controller.portal;

import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;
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
        if (!isSafeInternalPath(target)) {
            target = "/";
        }
        String query = request.getQueryString();
        if (query != null && (query.indexOf('\r') >= 0 || query.indexOf('\n') >= 0)) {
            query = null;
        }
        return "redirect:" + target + (query != null ? "?" + query : "");
    }

    static boolean isSafeInternalPath(String target) {
        if (target == null || target.isEmpty() || target.charAt(0) != '/') {
            return false;
        }
        if (target.startsWith("//") || target.indexOf('\\') >= 0 || target.indexOf(':') >= 0) {
            return false;
        }
        for (int i = 0; i < target.length(); i++) {
            if (target.charAt(i) < 0x20) {
                return false;
            }
        }
        return true;
    }
}
