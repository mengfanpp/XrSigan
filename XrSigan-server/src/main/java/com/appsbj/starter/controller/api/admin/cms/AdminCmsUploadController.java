package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.service.CmsImageUploadService;
import com.appsbj.starter.controller.api.admin.AdminApiSupport;
import com.appsbj.starter.user.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@ConditionalOnCmsEnabled
@RestController
@RequestMapping("/api/v1/admin/cms/upload")
public class AdminCmsUploadController {

    @Autowired private CmsImageUploadService imageUploadService;
    @Autowired private PermissionService permissionService;

    @PostMapping("/image")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(@RequestParam("file") MultipartFile file) {
        // 上传被 Banner / 链接等表单复用；有 cms-upload 或 cms-banners.create/update 均可
        String username = AdminApiSupport.currentUsername();
        boolean ok = permissionService != null && (
                permissionService.hasPermission(username, "cms-upload", "create")
                        || permissionService.hasPermission(username, "cms-banners", "create")
                        || permissionService.hasPermission(username, "cms-banners", "update")
                        || permissionService.hasPermission(username, "cms-links", "create")
                        || permissionService.hasPermission(username, "cms-links", "update")
                        || permissionService.hasPermission(username, "cms-articles", "create")
                        || permissionService.hasPermission(username, "cms-articles", "update")
                        || permissionService.hasPermission(username, "cms-pages", "create")
                        || permissionService.hasPermission(username, "cms-pages", "update")
                        || permissionService.hasPermission(username, "cms-site-settings", "update"));
        if (!ok) {
            AdminApiSupport.require(permissionService, "cms-upload", "create");
        }
        try {
            String url = imageUploadService.storeImage(file, username);
            return ResponseEntity.ok(ApiResponse.success("上传成功", Map.of("url", url)));
        } catch (ValidationException e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }
}
