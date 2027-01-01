package com.appsbj.sigan.controller.portal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalLegacyRedirectControllerTest {

    @Test
    void acceptsInternalPathsOnly() {
        assertTrue(PortalLegacyRedirectController.isSafeInternalPath("/"));
        assertTrue(PortalLegacyRedirectController.isSafeInternalPath("/about"));
        assertFalse(PortalLegacyRedirectController.isSafeInternalPath("//evil.example"));
        assertFalse(PortalLegacyRedirectController.isSafeInternalPath("/\\evil"));
        assertFalse(PortalLegacyRedirectController.isSafeInternalPath("https://evil.example"));
    }
}
