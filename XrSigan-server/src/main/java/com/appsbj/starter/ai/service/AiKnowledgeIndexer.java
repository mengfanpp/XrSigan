package com.appsbj.starter.ai.service;

import com.appsbj.starter.config.ai.AiModuleProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * 启动加载 / 管理端重建本地向量库（每知识库一个 SimpleVectorStore 分片）。
 */
@Component
@Order(50)
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@ConditionalOnProperty(name = "app.ai.rag.enabled", havingValue = "true", matchIfMissing = true)
public class AiKnowledgeIndexer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AiKnowledgeIndexer.class);

    private final AiRuntimeHolder runtimeHolder;
    private final AiModuleProperties properties;
    private final AiKnowledgeSourceService sourceService;
    private final AiDocumentTextExtractor textExtractor;
    private final ObjectProvider<AiKnowledgeReindexScheduler> reindexScheduler;
    private final AtomicBoolean indexing = new AtomicBoolean(false);
    private final AtomicBoolean asyncQueued = new AtomicBoolean(false);

    private volatile Instant lastIndexedAt;
    private volatile int lastDocumentCount;
    private volatile int lastChunkCount;
    private volatile String lastStorePath;
    private volatile String lastError;
    private volatile String indexingLibraryId;
    private volatile int indexingChunkDone;
    private volatile int indexingChunkTotal;

    public AiKnowledgeIndexer(AiRuntimeHolder runtimeHolder,
                              AiModuleProperties properties,
                              AiKnowledgeSourceService sourceService,
                              AiDocumentTextExtractor textExtractor,
                              ObjectProvider<AiKnowledgeReindexScheduler> reindexScheduler) {
        this.runtimeHolder = runtimeHolder;
        this.properties = properties;
        this.sourceService = sourceService;
        this.textExtractor = textExtractor;
        this.reindexScheduler = reindexScheduler;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Path shardDir = AiVectorStorePaths.librariesDir(properties);
            lastStorePath = shardDir.toString();
            VectorStore store = runtimeHolder.vectorStore();
            if (!(store instanceof AiLibraryVectorStore libraryStore)) {
                log.warn("AI RAG：AiLibraryVectorStore 未就绪，跳过加载本地向量库");
                return;
            }
            EmbeddingModel embeddingModel = runtimeHolder.embeddingModel();
            if (embeddingModel == null) {
                log.warn("AI RAG：EmbeddingModel 未就绪，跳过加载本地向量库");
                return;
            }
            libraryStore.bindEmbeddingModel(embeddingModel);
            LoadResult loaded = loadPersistedStores(libraryStore);
            if (!loaded.any()) {
                log.warn("AI RAG：本地向量库不存在（{} 或旧文件 {}），请在管理端手动「重建索引」",
                        shardDir, AiVectorStorePaths.legacyStore(properties));
                return;
            }
            lastIndexedAt = loaded.lastModified();
            lastError = null;
            log.info("AI RAG：已加载本地向量库 shards={} legacy={} dir={}（启动不自动重建）",
                    loaded.shardCount(), loaded.legacyLoaded(), shardDir);
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("AI RAG：加载本地向量库失败（对话仍可用，但可能无资料增强）", e);
        }
    }

    /** 全量重建：所有知识库。 */
    public IndexResult reindex() {
        return reindex(null);
    }

    /**
     * @param libraryId 非空则仅重建该库；空则全量
     */
    public IndexResult reindex(UUID libraryId) {
        asyncQueued.set(false);
        if (!indexing.compareAndSet(false, true)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "知识库正在重建，请稍后再试");
        }
        indexingLibraryId = libraryId != null ? libraryId.toString() : null;
        indexingChunkDone = 0;
        indexingChunkTotal = 0;
        try {
            if (libraryId != null) {
                return doReindexLibrary(libraryId);
            }
            return doReindexAll();
        } finally {
            indexing.set(false);
            indexingLibraryId = null;
            indexingChunkDone = 0;
            indexingChunkTotal = 0;
        }
    }

    /**
     * 内容变更后触发：小库可 async，否则提示手动。
     */
    public AutoReindexTrigger triggerAutoReindex(UUID libraryId, long changedBytes) {
        String mode = normalizeAutoMode(properties.getRag().getAutoReindex());
        if ("off".equals(mode)) {
            return new AutoReindexTrigger(false, false, mode, libraryId);
        }
        UUID target = libraryId != null ? libraryId : sourceService.requireDefaultLibrary().getId();
        boolean eligible = isAsyncEligible(target, changedBytes);
        if ("async".equals(mode) && eligible) {
            AiKnowledgeReindexScheduler scheduler = reindexScheduler.getIfAvailable();
            if (scheduler == null) {
                return new AutoReindexTrigger(false, true, mode, target);
            }
            if (indexing.get() || asyncQueued.get()) {
                return new AutoReindexTrigger(false, true, mode, target);
            }
            asyncQueued.set(true);
            indexingLibraryId = target.toString();
            scheduler.reindexLibraryAsync(target);
            return new AutoReindexTrigger(true, false, mode, target);
        }
        return new AutoReindexTrigger(false, true, mode, target);
    }

    public KnowledgeStatus status() {
        Path shardDir = AiVectorStorePaths.librariesDir(properties);
        Path legacy = AiVectorStorePaths.legacyStore(properties);
        boolean exists = Files.isDirectory(shardDir)
                || Files.isRegularFile(legacy)
                || hasAnyShardFile();
        List<String> allDirs = new ArrayList<>();
        for (AiKnowledgeSourceService.LibraryDirs lib : sourceService.listAllLibraryDirs()) {
            allDirs.addAll(lib.dirs());
        }
        return new KnowledgeStatus(
                indexing.get() || asyncQueued.get(),
                indexingLibraryId,
                exists,
                lastStorePath != null ? lastStorePath : shardDir.toString(),
                lastIndexedAt,
                lastDocumentCount,
                lastChunkCount,
                lastError,
                allDirs,
                sourceService.uploadRoot().toString(),
                (int) Math.min(Integer.MAX_VALUE, sourceService.countFiles()),
                sourceService.listLibraries().size(),
                normalizeAutoMode(properties.getRag().getAutoReindex()),
                indexingChunkDone,
                indexingChunkTotal
        );
    }

    public void removeLibraryStore(UUID libraryId) {
        if (libraryId == null) {
            return;
        }
        VectorStore store = runtimeHolder.vectorStore();
        if (store instanceof AiLibraryVectorStore libraryStore) {
            libraryStore.removeLibrary(libraryId.toString());
        }
        try {
            Files.deleteIfExists(AiVectorStorePaths.libraryStore(properties, libraryId.toString()));
            Files.deleteIfExists(AiVectorStorePaths.libraryMeta(properties, libraryId.toString()));
        } catch (Exception e) {
            log.warn("AI RAG：删除库向量文件失败 libraryId={}: {}", libraryId, e.getMessage());
        }
    }

    static LoadResult loadPersistedStores(AiLibraryVectorStore libraryStore, AiModuleProperties properties) throws Exception {
        libraryStore.clear();
        EmbeddingModel embeddingModel = libraryStore.embeddingModel();
        if (embeddingModel == null) {
            throw new IllegalStateException("EmbeddingModel 未绑定");
        }
        Path shardDir = AiVectorStorePaths.librariesDir(properties);
        int shardCount = 0;
        Instant latest = null;
        if (Files.isDirectory(shardDir)) {
            try (Stream<Path> walk = Files.list(shardDir)) {
                List<Path> files = walk
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().endsWith(".json"))
                        .sorted()
                        .toList();
                for (Path file : files) {
                    String name = file.getFileName().toString();
                    String libraryId = name.substring(0, name.length() - ".json".length());
                    SimpleVectorStore shard = SimpleVectorStore.builder(embeddingModel).build();
                    shard.load(file.toFile());
                    libraryStore.replaceLibrary(libraryId, shard);
                    shardCount++;
                    Instant mtime = Instant.ofEpochMilli(Files.getLastModifiedTime(file).toMillis());
                    if (latest == null || mtime.isAfter(latest)) {
                        latest = mtime;
                    }
                }
            }
        }
        boolean legacyLoaded = false;
        Path legacy = AiVectorStorePaths.legacyStore(properties);
        if (shardCount == 0 && Files.isRegularFile(legacy)) {
            SimpleVectorStore merged = SimpleVectorStore.builder(embeddingModel).build();
            merged.load(legacy.toFile());
            libraryStore.replaceLibrary(AiVectorStorePaths.LEGACY_MERGED_KEY, merged);
            legacyLoaded = true;
            latest = Instant.ofEpochMilli(Files.getLastModifiedTime(legacy).toMillis());
        }
        return new LoadResult(shardCount, legacyLoaded, latest != null ? latest : Instant.now());
    }

    private LoadResult loadPersistedStores(AiLibraryVectorStore libraryStore) throws Exception {
        return loadPersistedStores(libraryStore, properties);
    }

    private IndexResult doReindexAll() {
        requireReadyStore();
        int totalDocs = 0;
        int totalChunks = 0;
        List<String> paths = new ArrayList<>();
        VectorStore store = runtimeHolder.vectorStore();
        if (store instanceof AiLibraryVectorStore libraryStore) {
            libraryStore.removeLibrary(AiVectorStorePaths.LEGACY_MERGED_KEY);
        }
        for (var lib : sourceService.listLibraries()) {
            IndexResult one = doReindexLibrary(lib.getId());
            totalDocs += one.documentCount();
            totalChunks += one.chunkCount();
            if (StringUtils.hasText(one.storePath())) {
                paths.add(one.storePath());
            }
        }
        Path legacy = AiVectorStorePaths.legacyStore(properties);
        try {
            if (Files.isRegularFile(legacy)) {
                Path bak = Paths.get(legacy + ".bak");
                Files.move(legacy, bak, StandardCopyOption.REPLACE_EXISTING);
                Files.deleteIfExists(Paths.get(legacy + ".meta"));
            }
        } catch (Exception e) {
            log.warn("AI RAG：归档旧单一向量文件失败：{}", e.getMessage());
        }
        lastDocumentCount = totalDocs;
        lastChunkCount = totalChunks;
        lastIndexedAt = Instant.now();
        lastError = null;
        lastStorePath = AiVectorStorePaths.librariesDir(properties).toString();
        return new IndexResult(false, totalDocs, totalChunks, lastStorePath, null);
    }

    private IndexResult doReindexLibrary(UUID libraryId) {
        AiLibraryVectorStore libraryStore = requireReadyStore();
        EmbeddingModel embeddingModel = runtimeHolder.embeddingModel();
        if (embeddingModel == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "EmbeddingModel 未就绪");
        }
        libraryStore.bindEmbeddingModel(embeddingModel);

        String libraryIdStr = libraryId.toString();
        Path storePath = AiVectorStorePaths.libraryStore(properties, libraryIdStr);
        Path metaPath = AiVectorStorePaths.libraryMeta(properties, libraryIdStr);
        lastStorePath = storePath.toString();

        try {
            SourceBundle sources = collectSources(libraryId);
            List<Document> documents = loadDocuments(sources);
            TokenTextSplitter splitter = TokenTextSplitter.builder()
                    .withChunkSize(800)
                    .withMinChunkSizeChars(80)
                    .withMinChunkLengthToEmbed(20)
                    .withMaxNumChunks(10_000)
                    .withKeepSeparator(true)
                    .build();
            List<Document> chunks = documents.isEmpty() ? List.of() : splitter.apply(documents);

            SimpleVectorStore rebuilt = SimpleVectorStore.builder(embeddingModel).build();
            if (!chunks.isEmpty()) {
                addChunksInBatches(rebuilt, chunks, libraryIdStr);
            }
            Files.createDirectories(storePath.getParent());
            rebuilt.save(storePath.toFile());
            Files.writeString(metaPath, fingerprint(sources), StandardCharsets.UTF_8);
            libraryStore.replaceLibrary(libraryIdStr, rebuilt);

            // 旧合并文件里若仍有该库文档，删掉以免重复命中
            SimpleVectorStore legacy = libraryStore.get(AiVectorStorePaths.LEGACY_MERGED_KEY);
            if (legacy != null) {
                Filter.Expression expr = new Filter.Expression(
                        Filter.ExpressionType.EQ,
                        new Filter.Key("libraryId"),
                        new Filter.Value(libraryIdStr));
                legacy.delete(expr);
            }

            lastDocumentCount = documents.size();
            lastChunkCount = chunks.size();
            lastIndexedAt = Instant.now();
            lastError = null;
            return new IndexResult(false, documents.size(), chunks.size(), storePath.toString(), libraryId);
        } catch (ResponseStatusException e) {
            lastError = e.getReason();
            throw e;
        } catch (Exception e) {
            lastError = e.getMessage();
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "知识库重建失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()), e);
        }
    }

    private void addChunksInBatches(SimpleVectorStore store, List<Document> chunks, String libraryId) {
        int batchSize = properties.getRag().resolvedEmbedBatchSize();
        indexingChunkTotal = chunks.size();
        indexingChunkDone = 0;
        int batchCount = (chunks.size() + batchSize - 1) / batchSize;
        int batchNo = 0;
        for (int from = 0; from < chunks.size(); from += batchSize) {
            batchNo++;
            int to = Math.min(from + batchSize, chunks.size());
            List<Document> batch = List.copyOf(chunks.subList(from, to));
            try {
                store.add(batch);
            } catch (Exception first) {
                log.warn("AI RAG：库 {} 第 {}/{} 批写入失败，重试一次：{}",
                        libraryId, batchNo, batchCount, first.getMessage());
                try {
                    store.add(batch);
                } catch (Exception retry) {
                    String reason = retry.getMessage() != null
                            ? retry.getMessage()
                            : retry.getClass().getSimpleName();
                    throw new IllegalStateException(
                            "第 " + batchNo + "/" + batchCount + " 批（切块 " + (from + 1) + "-" + to
                                    + "）Embedding 失败：" + reason,
                            retry);
                }
            }
            indexingChunkDone = to;
            log.info("AI RAG：重建进度 library={} batch={}/{} chunks={}/{}",
                    libraryId, batchNo, batchCount, indexingChunkDone, indexingChunkTotal);
        }
    }

    private AiLibraryVectorStore requireReadyStore() {
        VectorStore store = runtimeHolder.vectorStore();
        if (!(store instanceof AiLibraryVectorStore libraryStore)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "向量库未就绪：请先在「AI 助手 → 配置」填写有效 API Key");
        }
        return libraryStore;
    }

    private boolean isAsyncEligible(UUID libraryId, long changedBytes) {
        long maxBytes = Math.max(0, properties.getRag().getAutoReindexMaxBytes());
        int maxFiles = Math.max(0, properties.getRag().getAutoReindexMaxLibraryFiles());
        if (changedBytes > maxBytes) {
            return false;
        }
        long fileCount = sourceService.countFiles(libraryId);
        return fileCount <= maxFiles;
    }

    private boolean hasAnyShardFile() {
        Path dir = AiVectorStorePaths.librariesDir(properties);
        if (!Files.isDirectory(dir)) {
            return false;
        }
        try (Stream<Path> walk = Files.list(dir)) {
            return walk.anyMatch(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json"));
        } catch (Exception e) {
            return false;
        }
    }

    private static String normalizeAutoMode(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "async";
        }
        String mode = raw.trim().toLowerCase(Locale.ROOT);
        if ("off".equals(mode) || "prompt".equals(mode) || "async".equals(mode)) {
            return mode;
        }
        return "async";
    }

    private SourceBundle collectSources(UUID libraryId) throws Exception {
        String defaultLibraryId = sourceService.requireDefaultLibrary().getId().toString();
        boolean includeClasspath = libraryId == null
                || libraryId.toString().equals(defaultLibraryId);

        List<Resource> classpath = new ArrayList<>();
        if (includeClasspath) {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            for (Resource resource : resolver.getResources("classpath*:ai-knowledge/**/*.md")) {
                if (resource.exists()) {
                    classpath.add(resource);
                }
            }
            classpath.sort(Comparator.comparing(r -> {
                String name = r.getFilename();
                return name != null ? name : r.getDescription();
            }));
        }

        List<IndexedFile> files = new ArrayList<>();
        for (AiKnowledgeSourceService.LibraryDirs lib : sourceService.listAllLibraryDirs()) {
            if (libraryId != null && !libraryId.equals(lib.libraryId())) {
                continue;
            }
            String libId = lib.libraryId().toString();
            for (String dir : lib.dirs()) {
                Path root;
                try {
                    root = sourceService.resolveReadableDir(dir);
                } catch (IllegalArgumentException e) {
                    log.warn("AI RAG：跳过非法目录 {}：{}", dir, e.getMessage());
                    continue;
                }
                if (!Files.isDirectory(root)) {
                    log.debug("AI RAG：额外目录不存在，跳过 {}", root);
                    continue;
                }
                try (Stream<Path> walk = Files.walk(root)) {
                    walk.filter(Files::isRegularFile)
                            .filter(p -> AiKnowledgeTagUtils.isAllowedExtension(
                                    AiKnowledgeTagUtils.normalizeExt(p.getFileName().toString())))
                            .sorted()
                            .forEach(p -> files.add(new IndexedFile(
                                    p,
                                    libId,
                                    List.of(),
                                    AiKnowledgeTagUtils.normalizeExt(p.getFileName().toString()),
                                    p.getFileName().toString(),
                                    "dir"
                            )));
                }
            }
        }
        for (AiKnowledgeSourceService.IndexedUpload uploaded : sourceService.listUploadsForIndex(libraryId)) {
            files.add(new IndexedFile(
                    uploaded.path(),
                    uploaded.libraryId(),
                    uploaded.tags(),
                    uploaded.fileExt(),
                    uploaded.originalName(),
                    "upload"
            ));
        }
        files.sort(Comparator.comparing(f -> f.path().toString()));
        return new SourceBundle(classpath, files, defaultLibraryId);
    }

    private List<Document> loadDocuments(SourceBundle sources) {
        List<Document> documents = new ArrayList<>();
        MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                .withHorizontalRuleCreateDocument(true)
                .withIncludeCodeBlock(true)
                .withIncludeBlockquote(true)
                .build();

        for (Resource resource : sources.classpath()) {
            MarkdownDocumentReader reader = new MarkdownDocumentReader(resource, config);
            for (Document doc : reader.get()) {
                Map<String, Object> meta = new LinkedHashMap<>(doc.getMetadata());
                applyCommonMeta(meta, sources.defaultLibraryId(), List.of(), "md",
                        filename(resource), "classpath:ai-knowledge/" + filename(resource));
                documents.add(Document.builder()
                        .text(doc.getText())
                        .metadata(meta)
                        .build());
            }
        }

        for (IndexedFile file : sources.files()) {
            try {
                String text = textExtractor.extract(file.path(), file.fileExt());
                if (!StringUtils.hasText(text)) {
                    continue;
                }
                Map<String, Object> meta = new LinkedHashMap<>();
                applyCommonMeta(meta, file.libraryId(), file.tags(), file.fileExt(),
                        file.originalName(), file.path().toString());
                documents.add(Document.builder()
                        .text(text)
                        .metadata(meta)
                        .build());
            } catch (Exception e) {
                log.warn("AI RAG：跳过无法解析的文件 {}", file.path(), e);
            }
        }
        return documents;
    }

    private static void applyCommonMeta(Map<String, Object> meta,
                                        String libraryId,
                                        List<String> tags,
                                        String fileExt,
                                        String originalName,
                                        String source) {
        meta.put("libraryId", libraryId != null ? libraryId : "");
        meta.put("fileExt", fileExt != null ? fileExt.toLowerCase(Locale.ROOT) : "");
        meta.put("originalName", originalName != null ? originalName : "");
        meta.put("source", source);
        List<String> tagList = tags != null ? tags : List.of();
        meta.put("tags", tagList);
        for (String tag : tagList) {
            meta.put(AiRagQueryContext.tagMetaKey(tag), Boolean.TRUE);
        }
    }

    private static String filename(Resource resource) {
        String name = resource.getFilename();
        return name != null ? name : resource.getDescription();
    }

    private static String fingerprint(SourceBundle sources) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update("v3-per-library-store".getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
        for (Resource resource : sources.classpath()) {
            digest.update(resource.getDescription().getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            try {
                digest.update(resource.getContentAsByteArray());
            } catch (Exception ignored) {
                // jar 描述已足够区分大部分变更
            }
            digest.update((byte) 0);
        }
        for (IndexedFile file : sources.files()) {
            digest.update(file.path().toString().getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(file.libraryId().getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(String.join(",", file.tags()).getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(Long.toString(Files.getLastModifiedTime(file.path()).toMillis()).getBytes(StandardCharsets.UTF_8));
            digest.update(Long.toString(Files.size(file.path())).getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private record IndexedFile(
            Path path,
            String libraryId,
            List<String> tags,
            String fileExt,
            String originalName,
            String origin
    ) {
    }

    private record SourceBundle(List<Resource> classpath, List<IndexedFile> files, String defaultLibraryId) {
    }

    record LoadResult(int shardCount, boolean legacyLoaded, Instant lastModified) {
        boolean any() {
            return shardCount > 0 || legacyLoaded;
        }
    }

    public record IndexResult(boolean skippedReuse, int documentCount, int chunkCount, String storePath, UUID libraryId) {
        public IndexResult(boolean skippedReuse, int documentCount, int chunkCount, String storePath) {
            this(skippedReuse, documentCount, chunkCount, storePath, null);
        }
    }

    public record AutoReindexTrigger(boolean started, boolean needsPrompt, String mode, UUID libraryId) {
    }

    public record KnowledgeStatus(
            boolean indexing,
            String indexingLibraryId,
            boolean storeFileExists,
            String storePath,
            Instant lastIndexedAt,
            int lastDocumentCount,
            int lastChunkCount,
            String lastError,
            List<String> extraDirs,
            String uploadDir,
            int uploadedFileCount,
            int libraryCount,
            String autoReindexMode,
            int indexingChunkDone,
            int indexingChunkTotal
    ) {
    }
}
