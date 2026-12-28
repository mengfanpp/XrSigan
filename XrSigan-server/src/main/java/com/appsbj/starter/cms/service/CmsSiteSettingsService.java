package com.appsbj.starter.cms.service;

import com.appsbj.starter.cms.dto.CmsSiteSettingsFormRequest;
import com.appsbj.starter.cms.model.CmsSiteSettings;

public interface CmsSiteSettingsService {

    CmsSiteSettings getOrCreate();

    CmsSiteSettings save(CmsSiteSettingsFormRequest request);
}
