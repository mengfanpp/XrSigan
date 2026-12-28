package com.appsbj.sigan.cms.config;

import com.appsbj.sigan.web.interceptor.InterceptorExcludePathContributor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import com.appsbj.sigan.cms.config.ConditionalOnCmsEnabled;

/** 兼容早期 CMS 静态上传路径，排除操作日志拦截。 */
@ConditionalOnCmsEnabled
@Component
@Order(10)
public class LegacyCmsUploadInterceptorExcludePathContributor implements InterceptorExcludePathContributor {

    @Override
    public Collection<String> excludePathPatterns() {
        return List.of("/uploads/**");
    }
}
