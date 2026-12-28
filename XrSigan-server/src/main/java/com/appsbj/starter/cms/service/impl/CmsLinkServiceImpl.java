package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.dto.CmsLinkFormRequest;
import com.appsbj.starter.cms.entity.CmsLink;
import com.appsbj.starter.cms.repository.CmsLinkRepository;
import com.appsbj.starter.cms.service.CmsLinkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

@ConditionalOnCmsEnabled
@Service
public class CmsLinkServiceImpl implements CmsLinkService {

    @Autowired
    private CmsLinkRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Page<CmsLink> searchForAdmin(String keyword, Integer statusFilter, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String pattern = kw == null ? null : "%" + kw.toLowerCase(Locale.ROOT) + "%";
        return repository.search(pattern, BaseObj.DELETED, statusFilter, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsLink> listForAdmin() {
        return repository.findAllActive(BaseObj.DELETED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsLink> listPublished() {
        return repository.findAllPublished();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsLink> findActiveById(UUID id) {
        return repository.findByIdAndStatusNot(id, BaseObj.DELETED);
    }

    @Override
    @Transactional
    public CmsLink create(CmsLinkFormRequest request) {
        CmsLink link = new CmsLink();
        link.setStatus(BaseObj.ENABLED);
        applyForm(link, request);
        return repository.save(link);
    }

    @Override
    @Transactional
    public CmsLink update(UUID id, CmsLinkFormRequest request) {
        CmsLink link = findEntity(id);
        applyForm(link, request);
        return repository.save(link);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        CmsLink link = findEntity(id);
        link.setStatus(BaseObj.DELETED);
        repository.save(link);
    }

    @Override
    @Transactional
    public void enable(UUID id) {
        CmsLink link = findEntity(id);
        link.setStatus(BaseObj.ENABLED);
        repository.save(link);
    }

    @Override
    @Transactional
    public void disable(UUID id) {
        CmsLink link = findEntity(id);
        link.setStatus(BaseObj.DISABLED);
        repository.save(link);
    }

    private CmsLink findEntity(UUID id) {
        return findActiveById(id).orElseThrow(() -> ValidationException.format("友情链接不存在"));
    }

    private static void applyForm(CmsLink link, CmsLinkFormRequest request) {
        String name = trim(request.getName());
        String url = trim(request.getUrl());
        if (name.isBlank()) {
            throw ValidationException.format("名称不能为空");
        }
        if (url.isBlank()) {
            throw ValidationException.format("链接不能为空");
        }
        link.setName(name);
        link.setUrl(url);
        link.setLogoUrl(trim(request.getLogoUrl()));
        link.setDescription(trim(request.getDescription()));
        link.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
