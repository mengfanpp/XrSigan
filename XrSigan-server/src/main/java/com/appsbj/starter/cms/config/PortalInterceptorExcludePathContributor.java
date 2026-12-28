package com.appsbj.starter.cms.config;

import com.appsbj.starter.web.interceptor.InterceptorExcludePathContributor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import com.appsbj.starter.cms.config.ConditionalOnCmsEnabled;

/**
 * 官网公开页不记录操作日志；路径由 {@link PortalPathProperties} 或 application.yml 配置。
 */
@ConditionalOnCmsEnabled
@Component
@Order(100)
public class PortalInterceptorExcludePathContributor implements InterceptorExcludePathContributor {

    @Autowired
    private PortalPathProperties portalPaths;

    @Override
    public Collection<String> excludePathPatterns() {
        return portalPaths.resolveOperationLogExcludePatterns();
    }
}
