package com.appsbj.sigan.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HtmlSanitizeTermsTest {

    @Test
    void stripsScriptFromTermsHtml() {
        String cleaned = HtmlSanitize.content("<p>条款</p><script>alert(1)</script>");
        assertTrue(cleaned.contains("条款"));
        assertFalse(cleaned.toLowerCase().contains("script"));
    }
}
