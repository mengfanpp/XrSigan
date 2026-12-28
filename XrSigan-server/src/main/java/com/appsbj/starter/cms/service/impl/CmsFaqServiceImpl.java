package com.appsbj.starter.cms.service.impl;

import com.appsbj.starter.base.entity.BaseObj;
import com.appsbj.starter.base.exception.ValidationException;
import com.appsbj.starter.cms.dto.CmsFaqFormRequest;
import com.appsbj.starter.cms.entity.CmsFaq;
import com.appsbj.starter.cms.repository.CmsFaqRepository;
import com.appsbj.starter.cms.service.CmsFaqService;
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
public class CmsFaqServiceImpl implements CmsFaqService {

    @Autowired
    private CmsFaqRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Page<CmsFaq> searchForAdmin(String keyword, Integer statusFilter, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String pattern = kw == null ? null : "%" + kw.toLowerCase(Locale.ROOT) + "%";
        return repository.search(pattern, BaseObj.DELETED, statusFilter, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsFaq> listPublished() {
        return repository.findAllPublished();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CmsFaq> findActiveById(UUID id) {
        return repository.findById(id).filter(f -> !BaseObj.DELETED.equals(f.getStatus()));
    }

    @Override
    @Transactional
    public CmsFaq create(CmsFaqFormRequest request) {
        CmsFaq faq = new CmsFaq();
        faq.setStatus(BaseObj.ENABLED);
        applyForm(faq, request);
        return repository.save(faq);
    }

    @Override
    @Transactional
    public CmsFaq update(UUID id, CmsFaqFormRequest request) {
        CmsFaq faq = findEntity(id);
        applyForm(faq, request);
        return repository.save(faq);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        CmsFaq faq = findEntity(id);
        faq.setStatus(BaseObj.DELETED);
        repository.save(faq);
    }

    @Override
    @Transactional
    public void enable(UUID id) {
        CmsFaq faq = findEntity(id);
        faq.setStatus(BaseObj.ENABLED);
        repository.save(faq);
    }

    @Override
    @Transactional
    public void disable(UUID id) {
        CmsFaq faq = findEntity(id);
        faq.setStatus(BaseObj.DISABLED);
        repository.save(faq);
    }

    private CmsFaq findEntity(UUID id) {
        return findActiveById(id).orElseThrow(() -> ValidationException.format("FAQ 不存在"));
    }

    private static void applyForm(CmsFaq faq, CmsFaqFormRequest request) {
        String question = trim(request.getQuestion());
        String answer = request.getAnswer() == null ? "" : request.getAnswer().trim();
        if (question.isBlank()) {
            throw ValidationException.format("问题不能为空");
        }
        if (answer.isBlank()) {
            throw ValidationException.format("回答不能为空");
        }
        faq.setQuestion(question);
        faq.setAnswer(answer);
        faq.setCategory(trim(request.getCategory()));
        faq.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
