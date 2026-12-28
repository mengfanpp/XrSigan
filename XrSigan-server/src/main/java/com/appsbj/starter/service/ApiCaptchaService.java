package com.appsbj.starter.service;

import com.appsbj.starter.security.captcha.CaptchaService;
import com.appsbj.starter.util.redis.RedisUtil;
import com.google.code.kaptcha.Producer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API 侧验证码：用 captchaId + Redis/内存存储，适配无 Session 的 JWT 登录。
 */
@Service
public class ApiCaptchaService {

    private static final Logger logger = LoggerFactory.getLogger(ApiCaptchaService.class);
    private static final String REDIS_KEY_PREFIX = "api_captcha:";
    private static final int EXPIRE_SECONDS = 5 * 60;

    private final ConcurrentHashMap<String, CaptchaEntry> memoryStore = new ConcurrentHashMap<>();

    @Autowired
    private CaptchaService captchaService;

    @Autowired
    private Producer kaptchaProducer;

    @Value("${redis.enabled:false}")
    private boolean redisEnabled;

    public boolean isCaptchaEnabled() {
        return captchaService.isCaptchaEnabled();
    }

    public CaptchaChallenge generate() {
        if (!isCaptchaEnabled()) {
            return null;
        }
        purgeExpiredMemory();
        String text = kaptchaProducer.createText();
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        store(captchaId, text.toUpperCase());
        BufferedImage image = kaptchaProducer.createImage(text);
        logger.debug("API 验证码已生成: id={}", captchaId);
        return new CaptchaChallenge(captchaId, image, EXPIRE_SECONDS);
    }

    public boolean validate(String captchaId, String userInput) {
        if (!isCaptchaEnabled()) {
            return true;
        }
        if (!StringUtils.hasText(captchaId) || !StringUtils.hasText(userInput)) {
            return false;
        }
        String stored = take(captchaId.trim());
        if (stored == null) {
            logger.warn("API 验证码不存在或已过期: id={}", captchaId);
            return false;
        }
        boolean ok = stored.equalsIgnoreCase(userInput.trim());
        if (!ok) {
            logger.debug("API 验证码校验失败: id={}", captchaId);
        }
        return ok;
    }

    private void store(String captchaId, String code) {
        if (redisEnabled && RedisUtil.isEnabled()) {
            try {
                RedisUtil.setValue(REDIS_KEY_PREFIX + captchaId, code, EXPIRE_SECONDS);
                return;
            } catch (Exception e) {
                logger.warn("Redis 存储验证码失败，回退内存: {}", e.getMessage());
            }
        }
        memoryStore.put(captchaId, new CaptchaEntry(code, System.currentTimeMillis() + EXPIRE_SECONDS * 1000L));
    }

    private String take(String captchaId) {
        if (redisEnabled && RedisUtil.isEnabled()) {
            try {
                String key = REDIS_KEY_PREFIX + captchaId;
                String value = RedisUtil.getString(key);
                if (value != null) {
                    RedisUtil.deleteKey(key);
                    return value;
                }
            } catch (Exception e) {
                logger.warn("Redis 读取验证码失败，尝试内存: {}", e.getMessage());
            }
        }
        CaptchaEntry entry = memoryStore.remove(captchaId);
        if (entry == null) {
            return null;
        }
        if (entry.expireAtMs() < System.currentTimeMillis()) {
            return null;
        }
        return entry.code();
    }

    private void purgeExpiredMemory() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, CaptchaEntry>> it = memoryStore.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, CaptchaEntry> e = it.next();
            if (e.getValue().expireAtMs() < now) {
                it.remove();
            }
        }
    }

    public record CaptchaChallenge(String captchaId, BufferedImage image, int expiresIn) {}

    private record CaptchaEntry(String code, long expireAtMs) {}
}
