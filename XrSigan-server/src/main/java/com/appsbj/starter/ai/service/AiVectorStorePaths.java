package com.appsbj.starter.ai.service;

import com.appsbj.starter.config.ai.AiModuleProperties;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地向量文件路径：兼容旧的单一 store，以及每库一个 shard。
 */
public final class AiVectorStorePaths {

    /** 迁移前单一文件加载到 composite 时的占位 key（含多库文档，靠 metadata 过滤）。 */
    public static final String LEGACY_MERGED_KEY = "__legacy_merged__";

    private AiVectorStorePaths() {
    }

    public static Path legacyStore(AiModuleProperties properties) {
        return Paths.get(properties.getRag().getStorePath()).toAbsolutePath().normalize();
    }

    public static Path librariesDir(AiModuleProperties properties) {
        Path legacy = legacyStore(properties);
        Path parent = legacy.getParent();
        if (parent == null) {
            return Paths.get("ai-vector-stores").toAbsolutePath().normalize();
        }
        return parent.resolve("ai-vector-stores").normalize();
    }

    public static Path libraryStore(AiModuleProperties properties, String libraryId) {
        return librariesDir(properties).resolve(libraryId + ".json").normalize();
    }

    public static Path libraryMeta(AiModuleProperties properties, String libraryId) {
        return Paths.get(libraryStore(properties, libraryId) + ".meta");
    }
}
