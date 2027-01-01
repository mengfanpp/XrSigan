package com.appsbj.sigan.ai.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiProviderUrlValidatorTest {

    @Test
    void acceptsHttpsProvider() {
        assertTrue(AiProviderUrlValidator.requireSafeBaseUrl(
                "https://dashscope.aliyuncs.com/compatible-mode/v1").startsWith("https://"));
    }

    @Test
    void rejectsMetadataAndNonHttp() {
        assertThrows(IllegalArgumentException.class,
                () -> AiProviderUrlValidator.requireSafeBaseUrl("http://169.254.169.254/"));
        assertThrows(IllegalArgumentException.class,
                () -> AiProviderUrlValidator.requireSafeBaseUrl("file:///etc/passwd"));
        assertThrows(IllegalArgumentException.class,
                () -> AiProviderUrlValidator.requireSafeBaseUrl("https://user:pass@example.com"));
    }
}
