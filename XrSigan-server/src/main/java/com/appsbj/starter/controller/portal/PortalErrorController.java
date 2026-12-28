package com.appsbj.starter.controller.portal;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 官网门户错误页。管理端错误由 XrSigan-console 处理。
 */
@Controller
public class PortalErrorController implements ErrorController {

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int statusCode = HttpStatus.INTERNAL_SERVER_ERROR.value();
        if (status != null) {
            try {
                statusCode = Integer.parseInt(status.toString());
            } catch (NumberFormatException ignored) {
                statusCode = HttpStatus.INTERNAL_SERVER_ERROR.value();
            }
        }

        model.addAttribute("homeUrl", "/");
        model.addAttribute("errorCode", statusCode);
        if (statusCode == HttpStatus.NOT_FOUND.value()) {
            model.addAttribute("pageTitle", "页面未找到");
            model.addAttribute("errorMessage", "页面未找到");
            model.addAttribute("errorDescription", "您访问的页面不存在。");
            return "portal/error/404";
        }
        if (statusCode == HttpStatus.FORBIDDEN.value()) {
            model.addAttribute("pageTitle", "访问被拒绝");
            model.addAttribute("errorMessage", "访问被拒绝");
            model.addAttribute("errorDescription", "您没有权限访问该页面。");
            return "portal/error/403";
        }
        model.addAttribute("pageTitle", "服务器错误");
        model.addAttribute("errorMessage", "服务器错误");
        model.addAttribute("errorDescription", "服务器遇到了一个错误，请稍后重试。");
        return "portal/error/500";
    }
}
