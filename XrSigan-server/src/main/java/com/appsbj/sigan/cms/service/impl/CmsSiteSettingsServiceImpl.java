package com.appsbj.sigan.cms.service.impl;

import com.appsbj.sigan.base.entity.BaseObj;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.cms.config.CmsSiteConfigKeys;
import com.appsbj.sigan.cms.dto.CmsSiteSettingsFormRequest;
import com.appsbj.sigan.cms.dto.config.CmsSiteBasicConfig;
import com.appsbj.sigan.cms.dto.config.CmsSiteContactConfig;
import com.appsbj.sigan.cms.dto.config.CmsSiteLegalConfig;
import com.appsbj.sigan.cms.dto.config.CmsSiteSeoConfig;
import com.appsbj.sigan.cms.model.CmsSiteSettings;
import com.appsbj.sigan.cms.service.CmsAnalyticsSanitizer;
import com.appsbj.sigan.cms.service.CmsSiteSettingsService;
import com.appsbj.sigan.system.entity.SystemConfig;
import com.appsbj.sigan.system.service.SystemConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Year;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsSiteSettingsServiceImpl implements CmsSiteSettingsService {

    private static final Logger logger = LoggerFactory.getLogger(CmsSiteSettingsServiceImpl.class);

    @Autowired
    private SystemConfigService systemConfigService;

    private final ObjectMapper objectMapper = JsonMapper.shared();

    @Override
    @Transactional(readOnly = true)
    public CmsSiteSettings getOrCreate() {
        CmsSiteBasicConfig basic = readConfig(CmsSiteConfigKeys.BASIC, CmsSiteBasicConfig.class, new CmsSiteBasicConfig());
        CmsSiteContactConfig contact = readConfig(CmsSiteConfigKeys.CONTACT, CmsSiteContactConfig.class, new CmsSiteContactConfig());
        CmsSiteSeoConfig seo = readConfig(CmsSiteConfigKeys.SEO, CmsSiteSeoConfig.class, new CmsSiteSeoConfig());
        CmsSiteLegalConfig legal = readConfig(CmsSiteConfigKeys.LEGAL, CmsSiteLegalConfig.class, new CmsSiteLegalConfig());
        return merge(basic, contact, seo, legal);
    }

    @Override
    @Transactional
    public CmsSiteSettings save(CmsSiteSettingsFormRequest request) {
        String siteName = trim(request.getSiteName());
        if (siteName.isBlank()) {
            throw ValidationException.format("站点名称不能为空");
        }

        CmsSiteBasicConfig basic = new CmsSiteBasicConfig();
        basic.setSiteName(siteName);
        basic.setSiteUrl(trim(request.getSiteUrl()));
        basic.setLogoUrl(trim(request.getLogoUrl()));
        basic.setSlogan(trim(request.getSlogan()));
        basic.setCompanyName(trim(request.getCompanyName()));
        writeConfig(CmsSiteConfigKeys.BASIC, "CMS站点基础信息", basic);

        CmsSiteContactConfig contact = new CmsSiteContactConfig();
        contact.setContactPhone(trim(request.getContactPhone()));
        contact.setContactEmail(trim(request.getContactEmail()));
        contact.setContactAddress(trim(request.getContactAddress()));
        contact.setContactWechat(trim(request.getContactWechat()));
        contact.setMapEmbedUrl(trim(request.getMapEmbedUrl()));
        writeConfig(CmsSiteConfigKeys.CONTACT, "CMS联系方式", contact);

        CmsSiteSeoConfig seo = new CmsSiteSeoConfig();
        seo.setDefaultSeoTitle(trim(request.getDefaultSeoTitle()));
        seo.setDefaultSeoDescription(trim(request.getDefaultSeoDescription()));
        seo.setDefaultSeoKeywords(trim(request.getDefaultSeoKeywords()));
        seo.setDefaultOgImage(trim(request.getDefaultOgImage()));
        seo.setAnalyticsCode(CmsAnalyticsSanitizer.sanitizeForSave(request.getAnalyticsCode()));
        seo.setGoogleAnalyticsId(normalizeGoogleAnalyticsId(trim(request.getGoogleAnalyticsId())));
        seo.setBaiduSiteVerification(trim(request.getBaiduSiteVerification()));
        seo.setSo360SiteVerification(trim(request.getSo360SiteVerification()));
        seo.setSeoAuthor(trim(request.getSeoAuthor()));
        seo.setDefaultRobots(trimOrDefault(request.getDefaultRobots(), "index, follow"));
        seo.setContentLanguage(trimOrDefault(request.getContentLanguage(), "zh"));
        writeConfig(CmsSiteConfigKeys.SEO, "CMS默认SEO与分析代码", seo);

        CmsSiteLegalConfig legal = new CmsSiteLegalConfig();
        legal.setCopyrightStartYear(request.getCopyrightStartYear() != null ? request.getCopyrightStartYear() : 2014);
        legal.setCopyrightEndYear(request.getCopyrightEndYear() != null ? request.getCopyrightEndYear() : Year.now().getValue());
        legal.setIcpNumber(trim(request.getIcpNumber()));
        legal.setIcpLink(trim(request.getIcpLink()));
        legal.setPoliceRecord(trim(request.getPoliceRecord()));
        legal.setPoliceLink(trim(request.getPoliceLink()));
        writeConfig(CmsSiteConfigKeys.LEGAL, "CMS版权与备案信息", legal);

        return merge(basic, contact, seo, legal);
    }

    /** 写入或更新一条 JSON 配置（供种子数据等场景复用） */
    @Transactional
    public void writeConfig(String key, String description, Object value) {
        try {
            String json = objectMapper.writeValueAsString(value);
            SystemConfig config = systemConfigService.findEntityByConfigKey(key).orElseGet(SystemConfig::new);
            if (config.getId() == null) {
                config.setConfigKey(key);
                config.setDescription(description);
                config.setStatus(BaseObj.ENABLED);
            }
            config.setConfigValue(json);
            config.setValueType(SystemConfig.ValueType.JSON);
            systemConfigService.save(config);
        } catch (JacksonException e) {
            logger.error("序列化 CMS 配置失败: {}", key, e);
            throw ValidationException.format("保存站点配置失败");
        }
    }

    public boolean hasAnySiteConfig() {
        return systemConfigService.findByConfigKey(CmsSiteConfigKeys.BASIC).isPresent();
    }

    private <T> T readConfig(String key, Class<T> type, T defaultValue) {
        return systemConfigService.findByConfigKey(key)
                .map(SystemConfig::getConfigValue)
                .filter(v -> v != null && !v.isBlank())
                .map(json -> {
                    try {
                        return objectMapper.readValue(json, type);
                    } catch (JacksonException e) {
                        logger.warn("解析 CMS 配置 {} 失败，使用默认值", key, e);
                        return defaultValue;
                    }
                })
                .orElse(defaultValue);
    }

    private static CmsSiteSettings merge(CmsSiteBasicConfig basic, CmsSiteContactConfig contact,
                                         CmsSiteSeoConfig seo, CmsSiteLegalConfig legal) {
        CmsSiteSettings s = new CmsSiteSettings();
        s.setSiteName(basic.getSiteName());
        s.setSiteUrl(basic.getSiteUrl());
        s.setLogoUrl(basic.getLogoUrl());
        s.setSlogan(basic.getSlogan());
        s.setCompanyName(basic.getCompanyName());
        s.setContactPhone(contact.getContactPhone());
        s.setContactEmail(contact.getContactEmail());
        s.setContactAddress(contact.getContactAddress());
        s.setContactWechat(contact.getContactWechat());
        s.setMapEmbedUrl(contact.getMapEmbedUrl());
        s.setDefaultSeoTitle(seo.getDefaultSeoTitle());
        s.setDefaultSeoDescription(seo.getDefaultSeoDescription());
        s.setDefaultSeoKeywords(seo.getDefaultSeoKeywords());
        s.setDefaultOgImage(seo.getDefaultOgImage());
        s.setAnalyticsCode(CmsAnalyticsSanitizer.sanitizeForOutput(seo.getAnalyticsCode()));
        s.setGoogleAnalyticsId(seo.getGoogleAnalyticsId());
        s.setBaiduSiteVerification(seo.getBaiduSiteVerification());
        s.setSo360SiteVerification(seo.getSo360SiteVerification());
        s.setSeoAuthor(seo.getSeoAuthor());
        s.setDefaultRobots(trimOrDefault(seo.getDefaultRobots(), "index, follow"));
        s.setContentLanguage(trimOrDefault(seo.getContentLanguage(), "zh"));
        s.setCopyrightStartYear(legal.getCopyrightStartYear());
        s.setCopyrightEndYear(legal.getCopyrightEndYear());
        s.setIcpNumber(legal.getIcpNumber());
        s.setIcpLink(legal.getIcpLink());
        s.setPoliceRecord(legal.getPoliceRecord());
        s.setPoliceLink(legal.getPoliceLink());
        return s;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String trimOrDefault(String value, String defaultValue) {
        String trimmed = trim(value);
        return trimmed.isBlank() ? defaultValue : trimmed;
    }

    private static String normalizeGoogleAnalyticsId(String value) {
        if (value.isBlank()) {
            return "";
        }
        if (!value.matches("^[A-Za-z0-9-]+$")) {
            throw ValidationException.format("Google Analytics 测量 ID 格式不合法（示例：G-XXXXXXXXXX）");
        }
        return value;
    }
}
