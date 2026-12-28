package com.appsbj.starter.storage.config;

import com.appsbj.starter.web.interceptor.InterceptorExcludePathContributor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * 文件访问路径排除操作日志拦截（/files/{id} 公开读取）。
 */
@Component
@Order(100)
public class UploadInterceptorExcludePathContributor implements InterceptorExcludePathContributor {

    @Override
    public Collection<String> excludePathPatterns() {
        return List.of("/files/**");
    }
}
