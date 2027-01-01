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

    @Test
    void blankLinksGetNoopenerAndUnsafeDataImagesAreDropped() {
        String cleaned = HtmlSanitize.content(
                "<a href=\"https://example.com\" target=\"_blank\">外链</a>"
                        + "<img src=\"data:text/html;base64,PHNjcmlwdD4=\">"
                        + "<img src=\"data:image/png;base64,aaa\">");
        assertTrue(cleaned.contains("noopener"));
        assertFalse(cleaned.contains("data:text/html"));
        assertTrue(cleaned.contains("data:image/png;base64,aaa"));
    }
}
