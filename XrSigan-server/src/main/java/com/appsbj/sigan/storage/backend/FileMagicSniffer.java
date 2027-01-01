package com.appsbj.sigan.storage.backend;

import java.util.Locale;

/**
 * 用文件头判断常见类型，避免只信客户端 Content-Type。
 */
public final class FileMagicSniffer {

    private FileMagicSniffer() {
    }

    public static String sniff(byte[] header) {
        if (header == null || header.length < 3) {
            return null;
        }
        if (header.length >= 3 && (header[0] & 0xff) == 0xff && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        if (header.length >= 8
                && header[0] == (byte) 0x89 && header[1] == 0x50 && header[2] == 0x4e && header[3] == 0x47) {
            return "image/png";
        }
        if (header.length >= 6
                && header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8') {
            return "image/gif";
        }
        if (header.length >= 12
                && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "image/webp";
        }
        if (header.length >= 2 && header[0] == 'B' && header[1] == 'M') {
            return "image/bmp";
        }
        if (header.length >= 4
                && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F') {
            return "application/pdf";
        }
        return null;
    }

    public static String resolveStoredType(String sniffed, String declared) {
        if (sniffed != null) {
            return sniffed;
        }
        if (declared == null || declared.isBlank()) {
            return "application/octet-stream";
        }
        String ct = declared.toLowerCase(Locale.ROOT).split(";")[0].trim();
        if (ct.startsWith("image/") || "application/pdf".equals(ct) || ct.startsWith("text/html")) {
            return "application/octet-stream";
        }
        return declared;
    }
}
