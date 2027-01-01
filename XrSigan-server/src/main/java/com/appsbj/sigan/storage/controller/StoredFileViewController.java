package com.appsbj.sigan.storage.controller;

import com.appsbj.sigan.storage.entity.StoredFile;
import com.appsbj.sigan.storage.service.StoredFileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.UUID;

/**
 * 受控文件访问入口（Spring MVC 版 BaseFileServlet）。
 * 通过数据库 ID 定位文件，本地读盘或 OSS 代理/CDN 跳转，不直接映射磁盘目录。
 * CMS 上传对访客公开，其余文件需要登录。
 */
@Controller
public class StoredFileViewController {

    @Autowired
    private StoredFileService storedFileService;

    @GetMapping("/files/{id}")
    public void view(@PathVariable UUID id,
                     HttpServletRequest request,
                     HttpServletResponse response) throws IOException {
        StoredFile file = storedFileService.findActiveById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!isPublicCmsFile(file) && !isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录后再访问该文件");
        }
        storedFileService.writeContent(id, request, response);
    }

    private static boolean isPublicCmsFile(StoredFile file) {
        return file.getBizModule() != null && "cms".equalsIgnoreCase(file.getBizModule());
    }

    private static boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() != null
                && !"anonymousUser".equals(authentication.getPrincipal());
    }
}
