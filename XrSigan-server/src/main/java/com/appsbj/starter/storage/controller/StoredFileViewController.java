package com.appsbj.starter.storage.controller;

import com.appsbj.starter.storage.service.StoredFileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.IOException;
import java.util.UUID;

/**
 * 受控文件访问入口（Spring MVC 版 BaseFileServlet）。
 * 通过数据库 ID 定位文件，本地读盘或 OSS 代理/CDN 跳转，不直接映射磁盘目录。
 */
@Controller
public class StoredFileViewController {

    @Autowired
    private StoredFileService storedFileService;

    @GetMapping("/files/{id}")
    public void view(@PathVariable UUID id,
                     HttpServletRequest request,
                     HttpServletResponse response) throws IOException {
        storedFileService.writeContent(id, request, response);
    }
}
