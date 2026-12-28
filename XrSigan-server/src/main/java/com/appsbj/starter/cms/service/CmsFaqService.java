package com.appsbj.starter.cms.service;

import com.appsbj.starter.cms.dto.CmsFaqFormRequest;
import com.appsbj.starter.cms.entity.CmsFaq;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsFaqService {

    Page<CmsFaq> searchForAdmin(String keyword, Integer statusFilter, Pageable pageable);

    List<CmsFaq> listPublished();

    Optional<CmsFaq> findActiveById(UUID id);

    CmsFaq create(CmsFaqFormRequest request);

    CmsFaq update(UUID id, CmsFaqFormRequest request);

    void delete(UUID id);

    void enable(UUID id);

    void disable(UUID id);
}
