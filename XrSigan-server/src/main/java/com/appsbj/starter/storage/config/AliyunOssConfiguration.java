package com.appsbj.starter.storage.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.appsbj.starter.storage.backend.aliyun.AliyunOssSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.upload.aliyun", name = "enabled", havingValue = "true")
public class AliyunOssConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(AliyunOssConfiguration.class);

    @Bean(destroyMethod = "shutdown")
    public OSS aliyunOssClient(UploadProperties uploadProperties) {
        UploadProperties.Aliyun aliyun = AliyunOssSupport.requireConfig(uploadProperties);
        String endpoint = AliyunOssSupport.normalizeEndpoint(aliyun.getEndpoint());
        logger.info("初始化阿里云 OSS 客户端: endpoint={}, bucket={}", endpoint, aliyun.getBucket());
        return new OSSClientBuilder().build(endpoint, aliyun.getAccessKeyId(), aliyun.getAccessKeySecret());
    }
}
