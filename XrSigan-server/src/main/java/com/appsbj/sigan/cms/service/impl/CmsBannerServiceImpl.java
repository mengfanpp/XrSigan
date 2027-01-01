package com.appsbj.sigan.cms.service.impl;

import com.appsbj.sigan.base.entity.BaseObj;
import com.appsbj.sigan.base.exception.ValidationException;
import com.appsbj.sigan.cms.dto.CmsBannerFormRequest;
import com.appsbj.sigan.cms.entity.CmsBanner;
import com.appsbj.sigan.cms.repository.CmsBannerRepository;
import com.appsbj.sigan.cms.service.CmsBannerService;
import com.appsbj.sigan.cms.service.CmsSafeUrl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsBannerServiceImpl implements CmsBannerService {

    @Autowired
    private CmsBannerRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Page<CmsBanner> searchForAdmin(String keyword, Integer statusFilter, String position, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String pattern = kw == null ? null : "%" + kw.toLowerCase(Locale.ROOT) + "%";
        String pos = position == null || position.isBlank() ? null : position.trim();
        return repository.search(pattern, BaseObj.DELETED, statusFilter, pos, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsBanner> listForAdmin() {
        return repository.findAllActive(BaseObj.DELETED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsBanner> listPublishedByPosition(String position) {
        String pos = position == null || position.isBlank() ? CmsBanner.POSITION_HOME : position.trim();
        return repository.findPublishedByPosition(pos);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsBanner> findActiveById(UUID id) {
        return repository.findByIdAndStatusNot(id, BaseObj.DELETED);
    }

    @Override
    @Transactional
    public CmsBanner create(CmsBannerFormRequest request) {
        CmsBanner banner = new CmsBanner();
        banner.setStatus(BaseObj.ENABLED);
        applyForm(banner, request);
        return repository.save(banner);
    }

    @Override
    @Transactional
    public CmsBanner update(UUID id, CmsBannerFormRequest request) {
        CmsBanner banner = findEntity(id);
        applyForm(banner, request);
        return repository.save(banner);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        CmsBanner banner = findEntity(id);
        banner.setStatus(BaseObj.DELETED);
        repository.save(banner);
    }

    @Override
    @Transactional
    public void enable(UUID id) {
        CmsBanner banner = findEntity(id);
        banner.setStatus(BaseObj.ENABLED);
        repository.save(banner);
    }

    @Override
    @Transactional
    public void disable(UUID id) {
        CmsBanner banner = findEntity(id);
        banner.setStatus(BaseObj.DISABLED);
        repository.save(banner);
    }

    private CmsBanner findEntity(UUID id) {
        return findActiveById(id).orElseThrow(() -> ValidationException.format("Banner 不存在"));
    }

    private static void applyForm(CmsBanner banner, CmsBannerFormRequest request) {
        String imageUrl = trim(request.getImageUrl());
        if (imageUrl.isBlank()) {
            throw ValidationException.format("图片 URL 不能为空");
        }
        banner.setTitle(trim(request.getTitle()));
        banner.setImageUrl(imageUrl);
        banner.setLinkUrl(CmsSafeUrl.requireSafe(request.getLinkUrl(), true));
        banner.setLinkTarget(normalizeTarget(request.getLinkTarget()));
        banner.setPosition(normalizePosition(request.getPosition()));
        banner.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
    }

    private static String normalizeTarget(String target) {
        String t = trim(target);
        return "_blank".equals(t) ? "_blank" : "_self";
    }

    private static String normalizePosition(String position) {
        String p = trim(position);
        return p.isBlank() ? CmsBanner.POSITION_HOME : p;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
