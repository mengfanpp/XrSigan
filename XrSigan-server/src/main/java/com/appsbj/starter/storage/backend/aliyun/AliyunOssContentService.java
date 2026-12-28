package com.appsbj.starter.storage.backend.aliyun;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.OSSObject;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.storage.config.UploadProperties;
import com.appsbj.starter.storage.entity.StoredFile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
@ConditionalOnProperty(prefix = "app.upload.aliyun", name = "enabled", havingValue = "true")
public class AliyunOssContentService {

    private static final int BUFFER_SIZE = 8192;

    private final OSS ossClient;
    private final UploadProperties uploadProperties;

    public AliyunOssContentService(OSS ossClient, UploadProperties uploadProperties) {
        this.ossClient = ossClient;
        this.uploadProperties = uploadProperties;
    }

    public String resolveCdnUrl(StoredFile file) {
        UploadProperties.Aliyun aliyun = uploadProperties.getAliyun();
        AliyunOssSupport.validateObjectKey(aliyun, file.getStoredPath());
        return AliyunOssSupport.resolveCdnUrl(aliyun, file.getStoredPath());
    }

    public void writeContent(StoredFile meta, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        UploadProperties.Aliyun aliyun = uploadProperties.getAliyun();
        String objectKey = meta.getStoredPath();
        AliyunOssSupport.validateObjectKey(aliyun, objectKey);

        String cdnUrl = AliyunOssSupport.resolveCdnUrl(aliyun, objectKey);
        if (cdnUrl != null) {
            response.sendRedirect(cdnUrl);
            return;
        }

        String bucket = aliyun.getBucket().trim();
        boolean inline = meta.isPreviewableImage() || meta.isPreviewableVideo() || meta.isPreviewablePdf();
        String contentType = resolveContentType(meta);
        String rangeHeader = request.getHeader(HttpHeaders.RANGE);

        response.reset();
        response.setHeader(HttpHeaders.CACHE_CONTROL, "private, max-age=3600");
        response.setContentType(contentType);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, buildContentDisposition(meta.getOriginalName(), inline));

        if (meta.isPreviewableVideo() && rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            streamRange(bucket, objectKey, rangeHeader, response);
            return;
        }

        try (OSSObject ossObject = ossClient.getObject(bucket, objectKey);
             InputStream in = ossObject.getObjectContent();
             OutputStream out = response.getOutputStream()) {
            if (ossObject.getObjectMetadata() != null && ossObject.getObjectMetadata().getContentLength() > 0) {
                response.setContentLengthLong(ossObject.getObjectMetadata().getContentLength());
            }
            in.transferTo(out);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private void streamRange(String bucket, String objectKey, String rangeHeader, HttpServletResponse response)
            throws IOException {
        long fileLength;
        try {
            fileLength = ossClient.getObjectMetadata(bucket, objectKey).getContentLength();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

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

        GetObjectRequest getObjectRequest = new GetObjectRequest(bucket, objectKey);
        getObjectRequest.setRange(start, end);

        long contentLength = end - start + 1;
        response.setStatus(HttpStatus.PARTIAL_CONTENT.value());
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + fileLength);
        response.setContentLengthLong(contentLength);

        try (OSSObject ossObject = ossClient.getObject(getObjectRequest);
             InputStream in = ossObject.getObjectContent();
             OutputStream out = response.getOutputStream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            long remaining = contentLength;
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

    private static String resolveContentType(StoredFile meta) {
        if (meta.getContentType() != null && !meta.getContentType().isBlank()) {
            return meta.getContentType();
        }
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    private static String buildContentDisposition(String originalName, boolean inline) {
        String encoded = URLEncoder.encode(originalName == null ? "file" : originalName, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return (inline ? "inline" : "attachment") + "; filename*=UTF-8''" + encoded;
    }
}
