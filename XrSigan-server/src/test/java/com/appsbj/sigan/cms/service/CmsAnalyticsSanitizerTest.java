package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.base.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CmsAnalyticsSanitizerTest {

    private static final String BAIDU_ID = "0123456789abcdef0123456789abcdef";

    @Test
    void rebuildsOfficialBaiduSnippet() {
        String raw = "<script>var _hmt=_hmt||[];(function(){var hm=document.createElement(\"script\");"
                + "hm.src=\"https://hm.baidu.com/hm.js?" + BAIDU_ID + "\";"
                + "var s=document.getElementsByTagName(\"script\")[0];s.parentNode.insertBefore(hm,s);})();</script>";
        String saved = CmsAnalyticsSanitizer.sanitizeForSave(raw);
        assertTrue(saved.contains("https://hm.baidu.com/hm.js?" + BAIDU_ID));
        assertFalse(saved.contains("alert"));
        assertEquals(saved, CmsAnalyticsSanitizer.sanitizeForOutput(raw));
        assertTrue(CmsAnalyticsSanitizer.sanitizeForSave(BAIDU_ID).contains(BAIDU_ID));
    }

    @Test
    void rebuildsCnzzAndLaSnippets() {
        String cnzz = "<script src=\"https://s4.cnzz.com/z_stat.php?id=1234567890&web_id=1234567890\"></script>";
        assertTrue(CmsAnalyticsSanitizer.sanitizeForSave(cnzz).contains("s4.cnzz.com/z_stat.php?id=1234567890"));

        String la = "<script charset=\"UTF-8\" id=\"LA_COLLECT\" src=\"//sdk.51.la/js-sdk-pro.min.js\"></script>"
                + "<script>LA.init({id:\"AbCd12\",ck:\"AbCd12\"})</script>";
        String saved = CmsAnalyticsSanitizer.sanitizeForSave(la);
        assertTrue(saved.contains("sdk.51.la"));
        assertTrue(saved.contains("AbCd12"));
    }

    @Test
    void rejectsArbitraryScriptAndDropsStoredXssOnOutput() {
        assertEquals("", CmsAnalyticsSanitizer.sanitizeForSave("  "));
        assertThrows(ValidationException.class,
                () -> CmsAnalyticsSanitizer.sanitizeForSave("<script>alert(1)</script>"));
        assertThrows(ValidationException.class,
                () -> CmsAnalyticsSanitizer.sanitizeForSave("<img src=x onerror=alert(1)>"));
        assertEquals("", CmsAnalyticsSanitizer.sanitizeForOutput("<script>alert(1)</script>"));
    }
}
