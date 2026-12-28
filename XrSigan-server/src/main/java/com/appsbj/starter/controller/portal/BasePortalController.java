package com.appsbj.starter.controller.portal;

import com.appsbj.starter.cms.config.PortalPathProperties;
import com.appsbj.starter.base.controller.BaseController;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BasePortalController extends BaseController {

    /** @deprecated 使用 {@link PortalPathProperties#path(String)} */
    @Deprecated
    public static final String PORTAL_BASE_PATH = "/portal";

    @Autowired
    protected PortalPathProperties portalPaths;
}
