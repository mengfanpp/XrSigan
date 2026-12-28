package com.appsbj.starter.ai.service;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;

/**
 * 估算提示词 token。优先 CL100K，失败时按字符粗算，避免绑死某一家分词器。
 */
public final class AiTokenEstimator {

    private static final Encoding ENCODING = loadEncoding();

    private AiTokenEstimator() {
    }

    public static int count(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        if (ENCODING != null) {
            try {
                return Math.max(1, ENCODING.countTokens(text));
            } catch (Exception ignored) {
                // 回退到字符估算
            }
        }
        return Math.max(1, (text.length() + 1) / 2);
    }

    public static String truncateToTokens(String text, int maxTokens) {
        if (text == null || text.isEmpty() || maxTokens <= 0) {
            return "";
        }
        if (count(text) <= maxTokens) {
            return text;
        }
        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (count(text.substring(0, mid)) <= maxTokens) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        if (low <= 0) {
            return text.substring(0, Math.min(text.length(), 1));
        }
        String cut = text.substring(0, low).trim();
        return cut.isEmpty() ? text.substring(0, low) : cut + "…";
    }

    private static Encoding loadEncoding() {
        try {
            return Encodings.newDefaultEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
