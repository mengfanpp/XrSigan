package com.appsbj.sigan.cms.service;

import com.appsbj.sigan.cms.dto.CmsSiteSettingsFormRequest;
import com.appsbj.sigan.cms.model.CmsSiteSettings;

public interface CmsSiteSettingsService {

    CmsSiteSettings getOrCreate();

    CmsSiteSettings save(CmsSiteSettingsFormRequest request);
}
