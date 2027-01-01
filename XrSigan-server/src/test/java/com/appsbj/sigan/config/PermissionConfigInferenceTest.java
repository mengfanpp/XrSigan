package com.appsbj.sigan.config;

import com.appsbj.sigan.cms.config.CmsModuleProperties;
import com.appsbj.sigan.config.ai.AiModuleProperties;
import com.appsbj.sigan.security.permission.PermissionInferenceHelper;
import com.appsbj.sigan.workflow.config.WorkflowModuleProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PermissionConfigInferenceTest {

    private PermissionConfig config;

    @BeforeEach
    void setUp() {
        config = new PermissionConfig();
        CmsModuleProperties cms = new CmsModuleProperties();
        cms.setEnabled(true);
        ReflectionTestUtils.setField(config, "cmsModuleProperties", cms);
        ReflectionTestUtils.setField(config, "workflowModuleProperties", new WorkflowModuleProperties());
        AiModuleProperties ai = new AiModuleProperties();
        ai.setEnabled(true);
        ReflectionTestUtils.setField(config, "aiModuleProperties", ai);
    }

    @Test
    void cmsUploadIsLeftToController() {
        assertFalse(config.requiresPermission("/api/v1/admin/cms/upload/image"));
    }

    @Test
    void operationLogExportMapsToList() {
        assertArrayEquals(
                new String[]{"operation-logs", "list"},
                PermissionInferenceHelper.inferPermission(
                        "/api/v1/admin/operation-logs/export", "POST", config));
        assertArrayEquals(
                new String[]{"operation-logs", "list"},
                PermissionInferenceHelper.inferPermission(
                        "/api/v1/admin/operation-logs/export/11111111-1111-1111-1111-111111111111/download",
                        "GET",
                        config));
    }

    @Test
    void cmsEnableMapsToUpdate() {
        assertArrayEquals(
                new String[]{"cms-articles", "update"},
                PermissionInferenceHelper.inferPermission(
                        "/api/v1/admin/cms/articles/11111111-1111-1111-1111-111111111111/enable",
                        "POST",
                        config));
        assertTrue(config.requiresPermission("/api/v1/admin/cms/articles/11111111-1111-1111-1111-111111111111/enable"));
    }

    @Test
    void aiSettingsAndKnowledgeAreSplitFromChat() {
        assertArrayEquals(
                new String[]{"ai", "settings"},
                PermissionInferenceHelper.inferPermission("/api/v1/admin/ai/settings", "PUT", config));
        assertArrayEquals(
                new String[]{"ai", "knowledge"},
                PermissionInferenceHelper.inferPermission("/api/v1/admin/ai/knowledge/reindex", "POST", config));
        assertFalse(config.requiresPermission("/api/v1/admin/ai/knowledge/status"));
    }
}
