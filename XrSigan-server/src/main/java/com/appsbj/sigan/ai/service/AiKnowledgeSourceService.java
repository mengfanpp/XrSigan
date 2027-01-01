package com.appsbj.sigan.ai.service;

import com.appsbj.sigan.ai.config.AiProviderConfigKeys;
import com.appsbj.sigan.ai.entity.AiKnowledgeFile;
import com.appsbj.sigan.ai.entity.AiKnowledgeLibrary;
import com.appsbj.sigan.ai.repository.AiKnowledgeFileRepository;
import com.appsbj.sigan.ai.repository.AiKnowledgeLibraryRepository;
import com.appsbj.sigan.config.ai.AiModuleProperties;
import com.appsbj.sigan.system.entity.SystemConfig;
import com.appsbj.sigan.system.service.SystemConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 知识库：分库、目录、多格式上传与标签。
 */
@Service
@Order(40)
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true")
@ConditionalOnProperty(name = "app.ai.rag.enabled", havingValue = "true", matchIfMissing = true)
public class AiKnowledgeSourceService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AiKnowledgeSourceService.class);
    private static final ObjectMapper MAPPER = JsonMapper.shared();

    private final SystemConfigService systemConfigService;
    private final AiModuleProperties moduleProperties;
    private final AiKnowledgeFileRepository fileRepository;
    private final AiKnowledgeLibraryRepository libraryRepository;
    private final AiKnowledgeUrlFetcher urlFetcher;

    public AiKnowledgeSourceService(SystemConfigService systemConfigService,
                                    AiModuleProperties moduleProperties,
                                    AiKnowledgeFileRepository fileRepository,
                                    AiKnowledgeLibraryRepository libraryRepository,
                                    AiKnowledgeUrlFetcher urlFetcher) {
        this.systemConfigService = systemConfigService;
        this.moduleProperties = moduleProperties;
        this.fileRepository = fileRepository;
        this.libraryRepository = libraryRepository;
        this.urlFetcher = urlFetcher;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureDefaultLibraryAndMigrate();
    }

    @Transactional
    public AiKnowledgeLibrary ensureDefaultLibraryAndMigrate() {
        AiKnowledgeLibrary def = libraryRepository.findByCode(AiKnowledgeLibrary.DEFAULT_CODE).orElseGet(() -> {
            AiKnowledgeLibrary created = new AiKnowledgeLibrary();
            created.setCode(AiKnowledgeLibrary.DEFAULT_CODE);
            created.setName("默认知识库");
            created.setDescription("系统默认库：接管原 YAML/数据库目录配置与未分库文件");
            return libraryRepository.save(created);
        });

        if (!StringUtils.hasText(def.getExtraDirsJson())) {
            List<String> legacy = readLegacyExtraDirs();
            def.setExtraDirsJson(toDirsJson(legacy));
            def = libraryRepository.save(def);
            log.info("AI 知识库：已将旧目录配置迁入默认库（{} 条）", legacy.size());
        }

        List<AiKnowledgeFile> orphans = fileRepository.findAll().stream()
                .filter(f -> f.getLibraryId() == null)
                .toList();
        if (!orphans.isEmpty()) {
            UUID defaultId = def.getId();
            for (AiKnowledgeFile file : orphans) {
                file.setLibraryId(defaultId);
                if (!StringUtils.hasText(file.getFileExt())) {
                    file.setFileExt(AiKnowledgeTagUtils.normalizeExt(file.getOriginalName()));
                }
            }
            fileRepository.saveAll(orphans);
            log.info("AI 知识库：已将 {} 个未分库文件迁入默认库", orphans.size());
        }
        return def;
    }

    public AiKnowledgeLibrary requireLibrary(UUID id) {
        return libraryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("知识库不存在"));
    }

    public AiKnowledgeLibrary requireDefaultLibrary() {
        return libraryRepository.findByCode(AiKnowledgeLibrary.DEFAULT_CODE)
                .orElseGet(this::ensureDefaultLibraryAndMigrate);
    }

    public List<AiKnowledgeLibrary> listLibraries() {
        ensureDefaultLibraryAndMigrate();
        return libraryRepository.findAllByOrderByCreatedAtAsc();
    }

    @Transactional
    public AiKnowledgeLibrary createLibrary(String code, String name, String description) {
        String normalizedCode = normalizeCode(code);
        if (libraryRepository.existsByCode(normalizedCode)) {
            throw new IllegalArgumentException("知识库编码已存在：" + normalizedCode);
        }
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("名称不能为空");
        }
        AiKnowledgeLibrary lib = new AiKnowledgeLibrary();
        lib.setCode(normalizedCode);
        lib.setName(name.trim());
        lib.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        lib.setExtraDirsJson("[]");
        return libraryRepository.save(lib);
    }

    @Transactional
    public AiKnowledgeLibrary updateLibrary(UUID id, String name, String description) {
        AiKnowledgeLibrary lib = requireLibrary(id);
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("名称不能为空");
        }
        lib.setName(name.trim());
        lib.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        return libraryRepository.save(lib);
    }

    @Transactional
    public void deleteLibrary(UUID id) {
        AiKnowledgeLibrary lib = requireLibrary(id);
        if (AiKnowledgeLibrary.DEFAULT_CODE.equals(lib.getCode())) {
            throw new IllegalArgumentException("不能删除默认知识库");
        }
        long files = fileRepository.countByLibraryId(id);
        if (files > 0) {
            throw new IllegalArgumentException("知识库下仍有 " + files + " 个上传文件，请先删除或迁移");
        }
        List<String> dirs = parseDirsJson(lib.getExtraDirsJson());
        if (!dirs.isEmpty()) {
            throw new IllegalArgumentException("知识库仍配置了索引目录，请先清空目录");
        }
        libraryRepository.delete(lib);
    }

    public Map<String, Object> buildDirsForm(UUID libraryId) {
        AiKnowledgeLibrary lib = libraryId != null ? requireLibrary(libraryId) : requireDefaultLibrary();
        List<String> dirs = parseDirsJson(lib.getExtraDirsJson());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("libraryId", lib.getId().toString());
        data.put("libraryCode", lib.getCode());
        data.put("dirs", dirs);
        data.put("source", "library");
        data.put("classpathPattern", "classpath*:ai-knowledge/**/*.md");
        data.put("uploadDir", uploadRoot().toString());
        data.put("allowedExtensions", List.of("md", "txt", "pdf", "doc", "docx", "xls", "xlsx"));
        return data;
    }

    @Transactional
    public Map<String, Object> saveDirs(UUID libraryId, List<String> rawDirs) {
        AiKnowledgeLibrary lib = libraryId != null ? requireLibrary(libraryId) : requireDefaultLibrary();
        List<String> normalized = normalizeDirs(rawDirs);
        lib.setExtraDirsJson(toDirsJson(normalized));
        libraryRepository.save(lib);
        Map<String, Object> result = buildDirsForm(lib.getId());
        result.put("needsReindex", true);
        return result;
    }

    /** 兼容旧 API：默认库目录。 */
    public Map<String, Object> buildDirsForm() {
        return buildDirsForm(null);
    }

    public Map<String, Object> saveDirs(List<String> rawDirs) {
        return saveDirs(null, rawDirs);
    }

    public List<String> resolveExtraDirs() {
        return resolveExtraDirs(requireDefaultLibrary().getId());
    }

    public List<String> resolveExtraDirs(UUID libraryId) {
        AiKnowledgeLibrary lib = requireLibrary(libraryId);
        return parseDirsJson(lib.getExtraDirsJson());
    }

    public List<LibraryDirs> listAllLibraryDirs() {
        List<LibraryDirs> result = new ArrayList<>();
        for (AiKnowledgeLibrary lib : listLibraries()) {
            result.add(new LibraryDirs(lib.getId(), lib.getCode(), parseDirsJson(lib.getExtraDirsJson())));
        }
        return result;
    }

    public Page<AiKnowledgeFile> searchFiles(UUID libraryId, String keyword, String tag, String origin, Pageable pageable) {
        String q = StringUtils.hasText(keyword) ? keyword.trim() : null;
        String t = StringUtils.hasText(tag) ? tag.trim() : null;
        String o = normalizeOrigin(origin);
        return fileRepository.search(libraryId, q, t, o, pageable);
    }

    public long countFiles() {
        return fileRepository.count();
    }

    public long countFiles(UUID libraryId) {
        return libraryId == null ? fileRepository.count() : fileRepository.countByLibraryId(libraryId);
    }

    public long countUploads(UUID libraryId) {
        if (libraryId == null) {
            return fileRepository.findAll().stream().filter(f -> f.getSourceUrl() == null).count();
        }
        return fileRepository.countByLibraryIdAndSourceUrlIsNull(libraryId);
    }

    public long countUrlIngests(UUID libraryId) {
        if (libraryId == null) {
            return fileRepository.findAll().stream().filter(f -> f.getSourceUrl() != null).count();
        }
        return fileRepository.countByLibraryIdAndSourceUrlIsNotNull(libraryId);
    }

    private static String normalizeOrigin(String origin) {
        if (!StringUtils.hasText(origin)) {
            return "all";
        }
        String o = origin.trim().toLowerCase(Locale.ROOT);
        if ("upload".equals(o) || "url".equals(o) || "all".equals(o)) {
            return o;
        }
        return "all";
    }

    public AiKnowledgeFile upload(MultipartFile file, String uploadedBy, UUID libraryId, String tagsRaw) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }
        AiKnowledgeLibrary lib = libraryId != null ? requireLibrary(libraryId) : requireDefaultLibrary();
        String original = file.getOriginalFilename();
        String ext = AiKnowledgeTagUtils.normalizeExt(original);
        if (!AiKnowledgeTagUtils.isAllowedExtension(ext)) {
            throw new IllegalArgumentException("不支持的文件类型，允许：md/txt/pdf/doc/docx/xls/xlsx");
        }
        long max = moduleProperties.getRag().getMaxUploadBytes();
        if (file.getSize() > max) {
            throw new IllegalArgumentException("文件过大，上限 " + (max / 1024 / 1024) + " MB");
        }
        String safeOriginal = Paths.get(original).getFileName().toString();
        Path root = uploadRoot();
        Files.createDirectories(root);

        String storedName = UUID.randomUUID() + "." + ext;
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("非法文件路径");
        }
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        AiKnowledgeFile entity = new AiKnowledgeFile();
        entity.setLibraryId(lib.getId());
        entity.setOriginalName(safeOriginal);
        entity.setStoredName(storedName);
        entity.setFileExt(ext);
        entity.setContentType(file.getContentType());
        entity.setSizeBytes(file.getSize());
        entity.setUploadedBy(uploadedBy);
        entity.setTags(AiKnowledgeTagUtils.joinTags(AiKnowledgeTagUtils.parseTags(tagsRaw)));
        try {
            return fileRepository.save(entity);
        } catch (RuntimeException e) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
                // ignore cleanup failure
            }
            throw e;
        }
    }

    /**
     * 抓取公开 URL 正文，保存为当前库下的 .md 上传文件（需手动重建索引）。
     */
    public UrlIngestResult ingestFromUrl(String rawUrl, String uploadedBy, UUID libraryId, String tagsRaw)
            throws IOException {
        AiKnowledgeLibrary lib = libraryId != null ? requireLibrary(libraryId) : requireDefaultLibrary();
        AiKnowledgeUrlFetcher.FetchedPage page = urlFetcher.fetch(rawUrl);
        byte[] bytes = page.markdown().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        long max = moduleProperties.getRag().getMaxUploadBytes();
        if (bytes.length > max) {
            throw new IllegalArgumentException("抓取内容过大，上限 " + (max / 1024 / 1024) + " MB");
        }

        String baseName = sanitizeFileName(page.title());
        if (!StringUtils.hasText(baseName)) {
            baseName = "web-page";
        }
        if (baseName.length() > 80) {
            baseName = baseName.substring(0, 80);
        }
        String safeOriginal = baseName + ".md";

        Path root = uploadRoot();
        Files.createDirectories(root);
        String storedName = UUID.randomUUID() + ".md";
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("非法文件路径");
        }
        Files.write(target, bytes);

        AiKnowledgeFile entity = new AiKnowledgeFile();
        entity.setLibraryId(lib.getId());
        entity.setOriginalName(safeOriginal);
        entity.setStoredName(storedName);
        entity.setFileExt("md");
        entity.setContentType("text/markdown");
        entity.setSizeBytes(bytes.length);
        entity.setUploadedBy(uploadedBy);
        String mergedTags = AiKnowledgeTagUtils.joinTags(
                AiKnowledgeTagUtils.parseTags(
                        StringUtils.hasText(tagsRaw) ? tagsRaw + ",url" : "url"));
        entity.setTags(mergedTags);
        entity.setSourceUrl(page.url());
        try {
            AiKnowledgeFile saved = fileRepository.save(entity);
            return new UrlIngestResult(saved, page.spaFallback());
        } catch (RuntimeException e) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
                // ignore
            }
            throw e;
        }
    }

    public record UrlIngestResult(AiKnowledgeFile file, boolean spaFallback) {
    }

    private static String sanitizeFileName(String title) {
        if (!StringUtils.hasText(title)) {
            return "";
        }
        String cleaned = title.trim()
                .replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned;
    }

    public UUID deleteFile(UUID id) {
        AiKnowledgeFile entity = fileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("文件不存在"));
        UUID libraryId = entity.getLibraryId();
        Path path = resolveStoredPath(entity);
        fileRepository.delete(entity);
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("删除知识库文件失败 path={}", path, e);
        }
        return libraryId;
    }

    public List<IndexedUpload> listUploadsForIndex() {
        return listUploadsForIndex(null);
    }

    public List<IndexedUpload> listUploadsForIndex(UUID libraryId) {
        List<IndexedUpload> list = new ArrayList<>();
        for (AiKnowledgeFile file : fileRepository.findAllByOrderByCreatedAtDesc()) {
            if (libraryId != null && (file.getLibraryId() == null || !libraryId.equals(file.getLibraryId()))) {
                continue;
            }
            Path path = resolveStoredPath(file);
            if (!Files.isRegularFile(path)) {
                log.warn("AI 知识库：库中有记录但磁盘缺失 {}", path);
                continue;
            }
            UUID libId = file.getLibraryId();
            if (libId == null) {
                libId = requireDefaultLibrary().getId();
            }
            list.add(new IndexedUpload(
                    path,
                    libId.toString(),
                    AiKnowledgeTagUtils.parseTags(file.getTags()),
                    StringUtils.hasText(file.getFileExt())
                            ? file.getFileExt()
                            : AiKnowledgeTagUtils.normalizeExt(file.getOriginalName()),
                    file.getOriginalName()
            ));
        }
        return list;
    }

    /** 估算库内上传文件总字节（目录源不计入，用于 async 门槛的粗略判断）。 */
    public long estimateUploadBytes(UUID libraryId) {
        long sum = 0L;
        for (AiKnowledgeFile file : fileRepository.findAllByOrderByCreatedAtDesc()) {
            if (libraryId != null && (file.getLibraryId() == null || !libraryId.equals(file.getLibraryId()))) {
                continue;
            }
            if (file.getSizeBytes() > 0) {
                sum += file.getSizeBytes();
            }
        }
        return sum;
    }

    public Path uploadRoot() {
        String configured = moduleProperties.getRag().getUploadDir();
        if (!StringUtils.hasText(configured)) {
            configured = System.getProperty("user.home") + "/.xrsigan/ai-knowledge-uploads";
        }
        return Paths.get(configured).toAbsolutePath().normalize();
    }

    public Path resolveStoredPath(AiKnowledgeFile file) {
        return uploadRoot().resolve(file.getStoredName()).normalize();
    }

    public Path resolveReadableDir(String dir) {
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        Path root = Paths.get(dir.trim());
        if (!root.isAbsolute()) {
            root = cwd.resolve(root).normalize();
            if (!root.startsWith(cwd)) {
                throw new IllegalArgumentException("相对路径不能跳出工作目录：" + dir);
            }
        } else {
            root = root.normalize();
        }
        return root;
    }

    public Map<String, Object> toLibraryDto(AiKnowledgeLibrary lib) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", lib.getId().toString());
        data.put("code", lib.getCode());
        data.put("name", lib.getName());
        data.put("description", lib.getDescription());
        data.put("dirs", parseDirsJson(lib.getExtraDirsJson()));
        data.put("fileCount", fileRepository.countByLibraryId(lib.getId()));
        data.put("uploadCount", fileRepository.countByLibraryIdAndSourceUrlIsNull(lib.getId()));
        data.put("urlCount", fileRepository.countByLibraryIdAndSourceUrlIsNotNull(lib.getId()));
        data.put("createdAt", lib.getCreatedAt());
        data.put("defaultLibrary", AiKnowledgeLibrary.DEFAULT_CODE.equals(lib.getCode()));
        return data;
    }

    private List<String> readLegacyExtraDirs() {
        Optional<SystemConfig> configOpt = systemConfigService.findByConfigKey(AiProviderConfigKeys.RAG_SOURCES);
        if (configOpt.isPresent() && StringUtils.hasText(configOpt.get().getConfigValue())) {
            try {
                JsonNode root = MAPPER.readTree(configOpt.get().getConfigValue());
                JsonNode arr = root.get("extraDirs");
                if (arr != null && arr.isArray()) {
                    List<String> dirs = new ArrayList<>();
                    for (JsonNode item : arr) {
                        String value = item != null && !item.isNull() ? item.asString() : null;
                        if (StringUtils.hasText(value)) {
                            dirs.add(value.trim());
                        }
                    }
                    return normalizeDirs(dirs);
                }
            } catch (Exception e) {
                log.warn("解析 ai.rag.sources 失败，回退 YAML：{}", e.getMessage());
            }
        }
        List<String> yaml = moduleProperties.getRag().getExtraDirs();
        return normalizeDirs(yaml != null ? yaml : List.of());
    }

    private List<String> normalizeDirs(List<String> rawDirs) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        if (rawDirs == null) {
            return List.of();
        }
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        for (String raw : rawDirs) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String trimmed = raw.trim();
            Path path = Paths.get(trimmed);
            if (path.isAbsolute()) {
                throw new IllegalArgumentException("索引目录只接受相对路径：" + trimmed);
            }
            Path resolved = cwd.resolve(path).normalize();
            if (!resolved.startsWith(cwd)) {
                throw new IllegalArgumentException("相对路径不能跳出工作目录：" + trimmed);
            }
            String relative = cwd.relativize(resolved).toString().replace('\\', '/');
            if (relative.isBlank()) {
                throw new IllegalArgumentException("不能把工作目录本身当作索引目录");
            }
            unique.add(relative);
        }
        return new ArrayList<>(unique);
    }

    private static String toDirsJson(List<String> dirs) {
        ArrayNode arr = MAPPER.createArrayNode();
        if (dirs != null) {
            for (String dir : dirs) {
                arr.add(dir);
            }
        }
        return arr.toString();
    }

    private List<String> parseDirsJson(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            JsonNode node = MAPPER.readTree(json);
            if (!node.isArray()) {
                return List.of();
            }
            List<String> dirs = new ArrayList<>();
            for (JsonNode item : node) {
                String value = item != null && !item.isNull() ? item.asString() : null;
                if (StringUtils.hasText(value)) {
                    dirs.add(value.trim());
                }
            }
            try {
                return normalizeDirs(dirs);
            } catch (IllegalArgumentException e) {
                log.warn("忽略不安全的知识库目录：{}", e.getMessage());
                return List.of();
            }
        } catch (Exception e) {
            log.warn("解析知识库目录 JSON 失败：{}", e.getMessage());
            return List.of();
        }
    }

    private static String normalizeCode(String code) {
        if (!StringUtils.hasText(code)) {
            throw new IllegalArgumentException("编码不能为空");
        }
        String c = code.trim().toLowerCase(Locale.ROOT);
        if (!c.matches("[a-z][a-z0-9_-]{1,62}")) {
            throw new IllegalArgumentException("编码需为 2–63 位小写字母开头，仅含字母数字_-");
        }
        return c;
    }

    public record LibraryDirs(UUID libraryId, String code, List<String> dirs) {
    }

    public record IndexedUpload(Path path, String libraryId, List<String> tags, String fileExt, String originalName) {
    }
}
