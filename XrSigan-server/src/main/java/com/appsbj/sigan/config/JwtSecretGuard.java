package com.appsbj.sigan.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 非本地环境禁止使用仓库里的默认 JWT 密钥。
 */
@Component
public class JwtSecretGuard implements ApplicationRunner {

    static final String DEV_DEFAULT_SECRET = "xrsigan-dev-only-change-me-please-use-a-long-secret";

    private static final Logger log = LoggerFactory.getLogger(JwtSecretGuard.class);

    private final Environment environment;

    @Value("${jwt.secret}")
    private String secret;

    public JwtSecretGuard(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!DEV_DEFAULT_SECRET.equals(secret)) {
            return;
        }
        boolean local = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> "dev".equals(profile) || "test".equals(profile));
        if (!local) {
            throw new IllegalStateException("未设置 JWT_SECRET，且当前不是本地开发环境");
        }
        log.warn("正在使用本地开发默认 JWT 密钥，生产环境必须设置 JWT_SECRET");
    }
}
