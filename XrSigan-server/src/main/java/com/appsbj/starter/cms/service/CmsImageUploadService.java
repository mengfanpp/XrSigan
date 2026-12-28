package com.appsbj.starter.cms.service;

import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;
import com.appsbj.starter.storage.backend.FileCategoryResolver;
import com.appsbj.starter.storage.entity.StoredFile;
import com.appsbj.starter.storage.service.StoredFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@ConditionalOnCmsEnabled
@Service
public class CmsImageUploadService {

    @Autowired
    private StoredFileService storedFileService;

    public String storeImage(MultipartFile file, String uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw ValidationException.format("请选择图片文件");
        }
        if (!FileCategoryResolver.isSafeRasterImage(file.getContentType(), file.getOriginalFilename())) {
            throw ValidationException.format("仅支持 JPG/PNG/GIF/WebP/BMP 图片，不支持 SVG");
        }
        StoredFile stored = storedFileService.upload(file, "cms", uploadedBy);
        return stored.getPublicUrl();
    }
}
