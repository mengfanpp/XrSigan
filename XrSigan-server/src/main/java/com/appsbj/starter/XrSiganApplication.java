package com.appsbj.starter;

import com.appsbj.starter.cms.config.CmsModuleProperties;
import com.appsbj.starter.config.ai.AiModuleProperties;
import com.appsbj.starter.workflow.config.WorkflowModuleProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * XrSigan 服务启动类
 */
@SpringBootApplication
@EntityScan(basePackages = {
    "com.appsbj.starter.base.entity",
    "com.appsbj.starter.user.entity",
    "com.appsbj.starter.system.entity",
    "com.appsbj.starter.storage.entity",
    "com.appsbj.starter.entity"
})
@EnableJpaRepositories(basePackages = {
    "com.appsbj.starter.user.repository",
    "com.appsbj.starter.system.repository",
    "com.appsbj.starter.storage.repository",
    "com.appsbj.starter.repository"
})
@EnableConfigurationProperties({WorkflowModuleProperties.class, CmsModuleProperties.class, AiModuleProperties.class})
@EnableJpaAuditing
@EnableAsync
@EnableScheduling
public class XrSiganApplication {

    private static final Logger logger = LoggerFactory.getLogger(XrSiganApplication.class);

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(XrSiganApplication.class, args);
        logStartupUrls(context.getEnvironment());
    }

    private static void logStartupUrls(Environment env) {
        String port = env.getProperty("local.server.port", env.getProperty("server.port", "8080"));
        String base = "http://localhost:" + port;
        boolean cmsEnabled = Boolean.parseBoolean(env.getProperty("app.cms.enabled", "false"));
        logger.info("=================================");
        logger.info("XrSigan 启动成功");
        logger.info("API: {}/api/v1/", base);
        logger.info("管理端: 请通过 /console/ 访问 XrSigan-console");
        if (cmsEnabled) {
            logger.info("官网门户: {}/", base);
        } else {
            logger.info("CMS 模块: 已关闭（app.cms.enabled=false），/ 将跳转到管理端");
        }
        logger.info("=================================");
    }
}
