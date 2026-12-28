package com.appsbj.starter.storage.backend;

import com.appsbj.starter.util.core.FileUtil;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

public final class StorageObjectPathBuilder {

    private StorageObjectPathBuilder() {
    }

    public static String buildObjectKey(String bizModule, String originalFilename) {
        String extension = FileUtil.getFileExtension(originalFilename).toLowerCase(Locale.ROOT);
        if (extension.isBlank()) {
            extension = "bin";
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String module = sanitizeModule(bizModule);
        String fileName = UUID.randomUUID() + "." + extension;
        return "files/" + module + "/" + month + "/" + fileName;
    }

    public static String sanitizeModule(String bizModule) {
        if (bizModule == null || bizModule.isBlank()) {
            return "general";
        }
        String module = bizModule.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-_]", "");
        return module.isBlank() ? "general" : module;
    }

    public static String normalizeKey(String key) {
        if (key == null) {
            return "";
        }
        return key.replace('\\', '/').replaceAll("^/+", "");
    }
}
