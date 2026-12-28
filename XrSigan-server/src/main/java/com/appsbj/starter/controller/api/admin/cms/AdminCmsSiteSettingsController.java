package com.appsbj.starter.controller.api.admin.cms;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.cms.dto.CmsSiteSettingsFormRequest;
import com.appsbj.starter.cms.model.CmsSiteSettings;
import com.appsbj.starter.cms.service.CmsSiteSettingsService;
import com.appsbj.starter.controller.api.admin.AdminApiSupport;
import com.appsbj.starter.user.service.PermissionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@ConditionalOnCmsEnabled
@RestController
@RequestMapping("/api/v1/admin/cms/site-settings")
public class AdminCmsSiteSettingsController {

    @Autowired private CmsSiteSettingsService siteSettingsService;
    @Autowired private PermissionService permissionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> get() {
        requireRead();
        return ResponseEntity.ok(ApiResponse.success("获取成功", toDto(siteSettingsService.getOrCreate())));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> save(
            @Valid @RequestBody CmsSiteSettingsFormRequest request) {
        AdminApiSupport.require(permissionService, "cms-site-settings", "update");
        try {
            return ResponseEntity.ok(ApiResponse.success("保存成功", toDto(siteSettingsService.save(request))));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error(e.getMessage()));
        }
    }

    private void requireRead() {
        String username = AdminApiSupport.currentUsername();
        boolean ok = permissionService != null && (
                permissionService.hasPermission(username, "cms-site-settings", "list")
                        || permissionService.hasPermission(username, "cms-site-settings", "read"));
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限：cms-site-settings.read");
        }
    }

    private Map<String, Object> toDto(CmsSiteSettings s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("siteName", s.getSiteName());
        m.put("siteUrl", s.getSiteUrl());
        m.put("logoUrl", s.getLogoUrl());
        m.put("slogan", s.getSlogan());
        m.put("companyName", s.getCompanyName());
        m.put("copyrightStartYear", s.getCopyrightStartYear());
        m.put("copyrightEndYear", s.getCopyrightEndYear());
        m.put("icpNumber", s.getIcpNumber());
        m.put("icpLink", s.getIcpLink());
        m.put("policeRecord", s.getPoliceRecord());
        m.put("policeLink", s.getPoliceLink());
        m.put("contactPhone", s.getContactPhone());
        m.put("contactEmail", s.getContactEmail());
        m.put("contactAddress", s.getContactAddress());
        m.put("contactWechat", s.getContactWechat());
        m.put("mapEmbedUrl", s.getMapEmbedUrl());
        m.put("defaultSeoTitle", s.getDefaultSeoTitle());
        m.put("defaultSeoDescription", s.getDefaultSeoDescription());
        m.put("defaultSeoKeywords", s.getDefaultSeoKeywords());
        m.put("defaultOgImage", s.getDefaultOgImage());
        m.put("analyticsCode", s.getAnalyticsCode());
        m.put("googleAnalyticsId", s.getGoogleAnalyticsId());
        m.put("baiduSiteVerification", s.getBaiduSiteVerification());
        m.put("so360SiteVerification", s.getSo360SiteVerification());
        m.put("seoAuthor", s.getSeoAuthor());
        m.put("defaultRobots", s.getDefaultRobots());
        m.put("contentLanguage", s.getContentLanguage());
        return m;
    }
}
