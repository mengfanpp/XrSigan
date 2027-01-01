package com.appsbj.sigan.storage.service.impl;

import com.appsbj.sigan.base.entity.BaseObj;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.storage.backend.FileMagicSniffer;
import com.appsbj.sigan.storage.backend.FileStorageBackendRegistry;
import com.appsbj.sigan.storage.backend.StorageResult;
import com.appsbj.sigan.storage.backend.aliyun.AliyunOssContentService;
import com.appsbj.sigan.storage.config.UploadProperties;
import com.appsbj.sigan.storage.entity.StoredFile;
import com.appsbj.sigan.storage.repository.StoredFileRepository;
import com.appsbj.sigan.storage.service.StoredFileService;
import com.appsbj.sigan.util.core.FileUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class StoredFileServiceImpl implements StoredFileService {

    private static final int BUFFER_SIZE = 8192;

    @Autowired
    private StoredFileRepository repository;
    @Autowired
    private FileStorageBackendRegistry storageBackendRegistry;
    @Autowired
    private UploadProperties uploadProperties;
    @Autowired(required = false)
    private AliyunOssContentService aliyunOssContentService;

    @Override
    @Transactional(readOnly = true)
    public Page<StoredFile> searchForAdmin(String keyword, String category, String storageType, String bizModule, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String pattern = kw == null ? null : "%" + kw.toLowerCase(Locale.ROOT) + "%";
        return repository.search(
                pattern,
                BaseObj.DELETED,
                normalizeFilter(category),
                normalizeFilter(storageType),
                normalizeFilter(bizModule),
                pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoredFile> findActiveById(UUID id) {
        return repository.findByIdAndStatusNot(id, BaseObj.DELETED);
    }

    @Override
    @Transactional
    public StoredFile upload(MultipartFile file, String bizModule, String uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw ValidationException.format("请选择要上传的文件");
        }
        if (file.getSize() > uploadProperties.getMaxSize()) {
            throw ValidationException.format("文件大小不能超过 " + FileUtil.formatFileSize(uploadProperties.getMaxSize()));
        }
        String sniffed = sniffContentType(file);
        if (file.getContentType() != null && file.getContentType().toLowerCase(Locale.ROOT).startsWith("image/")
                && (sniffed == null || !sniffed.startsWith("image/"))) {
            throw ValidationException.format("文件内容与图片类型不符");
        }

        StorageResult result = storageBackendRegistry.defaultBackend().store(file, bizModule);
        UUID id = UUID.randomUUID();
        StoredFile entity = new StoredFile();
        entity.setId(id);
        entity.setOriginalName(trimFileName(file.getOriginalFilename()));
        entity.setStoredPath(result.storedPath());
        entity.setPublicUrl(uploadProperties.buildPublicUrl(id));
        entity.setContentType(FileMagicSniffer.resolveStoredType(sniffed, result.contentType()));
        entity.setFileSize(result.fileSize());
        entity.setCategory(result.category());
        entity.setStorageType(result.storageType());
        entity.setBizModule(normalizeFilter(bizModule));
        entity.setUploadedBy(uploadedBy);
        entity.setStatus(BaseObj.ENABLED);
        return repository.save(entity);
    }

    @Override
    @Transactional
    public void delete(UUID id, boolean deletePhysical) {
        StoredFile file = findActiveById(id).orElseThrow(() -> ValidationException.format("文件不存在"));
        file.setStatus(BaseObj.DELETED);
        repository.save(file);
        if (deletePhysical) {
            storageBackendRegistry.require(file).delete(file.getStoredPath());
        }
    }

    @Override
    public Path resolveLocalPath(StoredFile file) {
        if (file == null || file.getStoredPath() == null || file.getStoredPath().isBlank()) {
            throw ValidationException.format("文件路径无效");
        }
        try {
            Path root = uploadProperties.resolveRoot().toRealPath();
            Path resolved = root.resolve(file.getStoredPath().replace('\\', '/')).normalize();
            if (!resolved.startsWith(root)) {
                throw ValidationException.format("非法文件路径");
            }
            return resolved;
        } catch (IOException e) {
            throw ValidationException.format("文件路径无效");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void writeContent(UUID id, HttpServletRequest request, HttpServletResponse response) throws IOException {
        StoredFile meta = findActiveById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (StoredFile.STORAGE_ALIYUN.equals(meta.getStorageType())) {
            if (aliyunOssContentService == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            aliyunOssContentService.writeContent(meta, request, response);
            return;
        }

        writeLocalContent(meta, request, response);
    }

    private void writeLocalContent(StoredFile meta, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Path filePath;
        try {
            filePath = resolveLocalPath(meta);
        } catch (ValidationException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!Files.isRegularFile(filePath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        long fileLength = Files.size(filePath);
        String contentType = resolveContentType(meta, filePath);
        boolean inline = meta.isPreviewableImage() || meta.isPreviewableVideo() || meta.isPreviewablePdf();

        response.reset();
        response.setHeader(HttpHeaders.CACHE_CONTROL, "private, max-age=3600");
        response.setContentType(contentType);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, buildContentDisposition(meta.getOriginalName(), inline));

        String rangeHeader = request.getHeader(HttpHeaders.RANGE);
        if (meta.isPreviewableVideo() && rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            streamLocalRange(filePath, fileLength, rangeHeader, response);
            return;
        }

        response.setContentLengthLong(fileLength);
        try (InputStream in = Files.newInputStream(filePath); OutputStream out = response.getOutputStream()) {
            in.transferTo(out);
        }
    }

    private static void streamLocalRange(Path filePath, long fileLength, String rangeHeader, HttpServletResponse response)
            throws IOException {
        String range = rangeHeader.substring("bytes=".length());
        long start = 0;
        long end = fileLength - 1;

        int dash = range.indexOf('-');
        if (dash >= 0) {
            if (dash > 0) {
                start = Long.parseLong(range.substring(0, dash));
            }
            if (dash + 1 < range.length()) {
                end = Long.parseLong(range.substring(dash + 1));
            }
        }
        if (start < 0 || end >= fileLength || start > end) {
            response.setStatus(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.value());
            response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + fileLength);
            return;
        }

        long contentLength = end - start + 1;
        response.setStatus(HttpStatus.PARTIAL_CONTENT.value());
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + fileLength);
        response.setContentLengthLong(contentLength);

        try (InputStream in = Files.newInputStream(filePath); OutputStream out = response.getOutputStream()) {
            in.skipNBytes(start);
            long remaining = contentLength;
            byte[] buffer = new byte[BUFFER_SIZE];
            while (remaining > 0) {
                int read = in.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                if (read <= 0) {
                    break;
                }
                out.write(buffer, 0, read);
                remaining -= read;
            }
        }
    }

    private static String resolveContentType(StoredFile meta, Path filePath) throws IOException {
        if (meta.getContentType() != null && !meta.getContentType().isBlank()) {
            return meta.getContentType();
        }
        String probed = Files.probeContentType(filePath);
        return probed != null ? probed : MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    private static String buildContentDisposition(String originalName, boolean inline) {
        String encoded = URLEncoder.encode(originalName == null ? "file" : originalName, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return (inline ? "inline" : "attachment") + "; filename*=UTF-8''" + encoded;
    }

    private static String trimFileName(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String trimmed = name.trim();
        return trimmed.length() > 255 ? trimmed.substring(0, 255) : trimmed;
    }

    private static String sniffContentType(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(16);
            return FileMagicSniffer.sniff(header);
        } catch (IOException e) {
            return null;
        }
    }

    private static String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
