package com.appsbj.sigan.service;

import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.service.UserService;
import com.appsbj.sigan.util.redis.RedisUtil;
import com.appsbj.sigan.util.mail.EMailSender;
import com.appsbj.sigan.util.mail.SendEMailException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;

/**
 * 忘记密码服务
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@Service
public class ForgotPasswordService {
    
    private static final Logger logger = LoggerFactory.getLogger(ForgotPasswordService.class);
    
    /**
     * Redis Key 前缀
     */
    private static final String REDIS_KEY_PREFIX_VERIFICATION_CODE = "forgot_password:code:";
    private static final String REDIS_KEY_PREFIX_SEND_TIME = "forgot_password:send_time:";
    
    /**
     * 验证码过期时间（秒）：5分钟
     */
    private static final int VERIFICATION_CODE_EXPIRE_SECONDS = 5 * 60;
    
    /**
     * 发送间隔限制（秒）：1分钟
     */
    private static final int SEND_INTERVAL_SECONDS = 60;
    
    @Autowired
    private UserService userService;
    
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    public void setPasswordEncoder(@Lazy PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }
    
    @Value("${redis.enabled:false}")
    private boolean redisEnabled;
    
    /**
     * 生成6位数字验证码
     */
    private String generateVerificationCode() {
        SecureRandom random = new SecureRandom();
        int code = 100000 + random.nextInt(900000); // 生成100000-999999之间的随机数
        return String.valueOf(code);
    }
    
    /**
     * 发送验证码邮件
     * 
     * @param email 用户邮箱
     * @return 发送结果消息
     */
    public String sendVerificationCode(String email) {
        if (!StringUtils.hasText(email)) {
            return "邮箱不能为空";
        }
        
        // 首先检查 Redis 是否可用（必须可用才能使用此功能）
        if (!redisEnabled || !RedisUtil.isPoolReady()) {
            logger.error("Redis未启用或未就绪，忘记密码功能无法使用");
            return "系统配置错误：Redis未启用，请联系管理员";
        }
        
        // 检查用户是否存在
        User user = userService.findByEmail(email);
        if (user == null) {
            logger.warn("发送验证码失败：用户不存在 - {}", email);
            // 提示用户邮箱未注册
            return "该邮箱未注册，请检查邮箱地址是否正确";
        }
        
        // 检查发送间隔（1分钟内只能发送1次）
        String sendTimeKey = REDIS_KEY_PREFIX_SEND_TIME + email;
        String codeKey = REDIS_KEY_PREFIX_VERIFICATION_CODE + email;
        String verificationCode;
        try {
            String lastSendTime = RedisUtil.getString(sendTimeKey);

            if (lastSendTime != null) {
                try {
                    long lastSend = Long.parseLong(lastSendTime);
                    long now = System.currentTimeMillis();
                    long elapsed = (now - lastSend) / 1000; // 转换为秒

                    if (elapsed < SEND_INTERVAL_SECONDS) {
                        long remaining = SEND_INTERVAL_SECONDS - elapsed;
                        logger.warn("发送验证码失败：发送过于频繁 - {}, 剩余 {} 秒", email, remaining);
                        return "发送过于频繁，请" + remaining + "秒后再试";
                    }
                } catch (NumberFormatException e) {
                    logger.error("解析上次发送时间失败", e);
                }
            }

            verificationCode = generateVerificationCode();
            RedisUtil.setValue(codeKey, verificationCode, VERIFICATION_CODE_EXPIRE_SECONDS);
            RedisUtil.setValue(sendTimeKey, String.valueOf(System.currentTimeMillis()), SEND_INTERVAL_SECONDS);
        } catch (Exception e) {
            logger.error("写入忘记密码验证码失败 - 邮箱: {}", email, e);
            return "系统繁忙，请稍后重试";
        }

        // 发送邮件
        try {
            String subject = "密码重置验证码";
            String content = buildEmailContent(user.getRealName(), verificationCode);
            
            EMailSender emailSender = new EMailSender();
            emailSender.send(email, null, subject, content);
            
            logger.info("密码重置验证码已发送 - 邮箱: {}, 用户: {}", email, user.getUsername());
            return "验证码已发送，请查收邮件";
            
        } catch (SendEMailException e) {
            logger.error("发送验证码邮件失败 - 邮箱: {}", email, e);
            try {
                RedisUtil.deleteKey(codeKey);
                RedisUtil.deleteKey(sendTimeKey);
            } catch (Exception cleanupError) {
                logger.warn("清理忘记密码验证码失败 - 邮箱: {}", email, cleanupError);
            }
            return "邮件发送失败：" + e.getMessage() + "，请检查邮件配置或稍后重试";
        }
    }
    
    /**
     * 验证验证码并重置密码
     * 
     * @param email 用户邮箱
     * @param verificationCode 验证码
     * @param newPassword 新密码（前端已加密）
     * @return 重置结果消息
     */
    public String resetPassword(String email, String verificationCode, String newPassword) {
        if (!StringUtils.hasText(email)) {
            return "邮箱不能为空";
        }
        
        if (!StringUtils.hasText(verificationCode)) {
            return "验证码不能为空";
        }
        
        if (!StringUtils.hasText(newPassword)) {
            return "新密码不能为空";
        }
        
        // 检查用户是否存在
        User user = userService.findByEmail(email);
        if (user == null) {
            logger.warn("重置密码失败：用户不存在 - {}", email);
            return "用户不存在";
        }
        
        // 首先检查 Redis 是否可用
        if (!redisEnabled || !RedisUtil.isPoolReady()) {
            logger.error("Redis未启用或未就绪，无法验证验证码");
            return "系统配置错误：Redis未启用，请联系管理员";
        }
        
        // 验证验证码
        String codeKey = REDIS_KEY_PREFIX_VERIFICATION_CODE + email;
        String storedCode;
        try {
            storedCode = RedisUtil.getString(codeKey);
        } catch (Exception e) {
            logger.error("读取忘记密码验证码失败 - 邮箱: {}", email, e);
            return "系统繁忙，请稍后重试";
        }
        
        if (storedCode == null) {
            logger.warn("重置密码失败：验证码已过期或不存在 - {}", email);
            return "验证码已过期，请重新获取";
        }
        
        if (!storedCode.equals(verificationCode)) {
            logger.warn("重置密码失败：验证码错误 - {}", email);
            return "验证码错误，请重新输入";
        }
        
        // 验证通过，删除验证码（防止重复使用）
        try {
            RedisUtil.deleteKey(codeKey);
        } catch (Exception e) {
            logger.error("删除忘记密码验证码失败 - 邮箱: {}", email, e);
            return "系统繁忙，请稍后重试";
        }
        
        // 更新密码
        try {
            // 注意：newPassword 是前端 SHA-256 加密后的密码
            // 使用 UserService 的 updatePassword 方法，包含验证、历史检查等
            // 跳过历史检查（忘记密码场景允许使用历史密码）
            String error = userService.updatePassword(user, newPassword, true);
            if (error != null) {
                logger.warn("重置密码验证失败 - 用户: {}, 错误: {}", user.getUsername(), error);
                return error;
            }
            
            logger.info("密码重置成功 - 用户: {}", user.getUsername());
            return "密码重置成功";
            
        } catch (Exception e) {
            logger.error("重置密码失败 - 用户: {}", user.getUsername(), e);
            return "密码重置失败，请稍后重试";
        }
    }
    
    /**
     * 构建邮件内容
     */
    private String buildEmailContent(String realName, String verificationCode) {
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<meta charset='UTF-8'>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }" +
                ".container { max-width: 600px; margin: 0 auto; padding: 20px; }" +
                ".header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 20px; text-align: center; border-radius: 5px 5px 0 0; }" +
                ".content { background: #f9f9f9; padding: 30px; border-radius: 0 0 5px 5px; }" +
                ".code-box { background: white; border: 2px dashed #667eea; padding: 20px; text-align: center; margin: 20px 0; border-radius: 5px; }" +
                ".code { font-size: 32px; font-weight: bold; color: #667eea; letter-spacing: 5px; }" +
                ".footer { text-align: center; margin-top: 20px; color: #999; font-size: 12px; }" +
                ".warning { color: #e74c3c; font-size: 14px; margin-top: 15px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h1>密码重置验证码</h1>" +
                "</div>" +
                "<div class='content'>" +
                "<p>尊敬的" + (realName != null ? realName : "用户") + "，</p>" +
                "<p>您正在申请重置密码，验证码如下：</p>" +
                "<div class='code-box'>" +
                "<div class='code'>" + verificationCode + "</div>" +
                "</div>" +
                "<p>验证码有效期为 <strong>5分钟</strong>，请及时使用。</p>" +
                "<p class='warning'>⚠️ 如果您没有申请重置密码，请忽略此邮件。</p>" +
                "</div>" +
                "<div class='footer'>" +
                "<p>此邮件由系统自动发送，请勿回复。</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }
}

