package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.base.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CmsSafeUrlTest {

    @Test
    void acceptsInternalAndHttpUrls() {
        assertTrue(CmsSafeUrl.isSafe("/about"));
        assertTrue(CmsSafeUrl.isSafe("https://example.com/path"));
        assertTrue(CmsSafeUrl.isSafe("mailto:support@example.com"));
        assertEquals("/articles", CmsSafeUrl.requireSafe(" /articles ", false));
        assertEquals("", CmsSafeUrl.requireSafe("  ", true));
    }

    @Test
    void rejectsJavascriptAndProtocolRelativeUrls() {
        assertFalse(CmsSafeUrl.isSafe("javascript:alert(1)"));
        assertFalse(CmsSafeUrl.isSafe("//evil.example"));
        assertFalse(CmsSafeUrl.isSafe("data:text/html,hi"));
        assertEquals("", CmsSafeUrl.safeOrEmpty("javascript:alert(1)"));
        assertThrows(ValidationException.class, () -> CmsSafeUrl.requireSafe("javascript:alert(1)", false));
    }
}
