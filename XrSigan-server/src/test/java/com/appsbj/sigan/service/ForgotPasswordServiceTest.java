package com.appsbj.sigan.service;

import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.service.UserService;
import com.appsbj.sigan.util.redis.RedisUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForgotPasswordServiceTest {

    private static final String EMAIL = "user@example.com";
    private static final String CODE_KEY = "forgot_password:code:" + EMAIL;

    @Mock
    private UserService userService;

    @InjectMocks
    private ForgotPasswordService service;

    private MockedStatic<RedisUtil> redis;
    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "redisEnabled", true);
        user = new User();
        user.setUsername("admin");
        user.setEmail(EMAIL);
        redis = Mockito.mockStatic(RedisUtil.class);
        redis.when(RedisUtil::isPoolReady).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        redis.close();
    }

    @Test
    void resetPasswordConsumesCodeAtomically() {
        when(userService.findByEmail(EMAIL)).thenReturn(user);
        redis.when(() -> RedisUtil.getAndDelete(CODE_KEY)).thenReturn("123456");
        when(userService.updatePassword(user, "hashed", true)).thenReturn(null);

        assertEquals("密码重置成功", service.resetPassword(EMAIL, "123456", "hashed"));
        redis.verify(() -> RedisUtil.getAndDelete(CODE_KEY));
        redis.verify(() -> RedisUtil.getString(CODE_KEY), never());
        redis.verify(() -> RedisUtil.deleteKey(CODE_KEY), never());
    }

    @Test
    void secondResetWithSameCodeIsRejected() {
        when(userService.findByEmail(EMAIL)).thenReturn(user);
        redis.when(() -> RedisUtil.getAndDelete(CODE_KEY)).thenReturn("123456", (String) null);
        when(userService.updatePassword(user, "hashed", true)).thenReturn(null);

        assertEquals("密码重置成功", service.resetPassword(EMAIL, "123456", "hashed"));
        assertEquals("验证码已过期，请重新获取", service.resetPassword(EMAIL, "123456", "hashed"));
        verify(userService).updatePassword(user, "hashed", true);
    }

    @Test
    void wrongCodeIsRejectedAfterAtomicConsume() {
        when(userService.findByEmail(EMAIL)).thenReturn(user);
        redis.when(() -> RedisUtil.getAndDelete(CODE_KEY)).thenReturn("123456");

        assertEquals("验证码错误，请重新输入", service.resetPassword(EMAIL, "000000", "hashed"));
        verify(userService, never()).updatePassword(eq(user), eq("hashed"), anyBoolean());
    }

    @Test
    void missingCodeIsTreatedAsExpired() {
        when(userService.findByEmail(EMAIL)).thenReturn(user);
        redis.when(() -> RedisUtil.getAndDelete(CODE_KEY)).thenReturn(null);

        assertEquals("验证码已过期，请重新获取", service.resetPassword(EMAIL, "123456", "hashed"));
        verify(userService, never()).updatePassword(eq(user), eq("hashed"), anyBoolean());
    }

    @Test
    void unknownEmailDoesNotRevealRegistration() {
        when(userService.findByEmail(EMAIL)).thenReturn(null);
        assertEquals("验证码已发送，请查收邮件", service.sendVerificationCode(EMAIL));
    }

    @Test
    void redisReadFailureDoesNotResetPassword() {
        when(userService.findByEmail(EMAIL)).thenReturn(user);
        redis.when(() -> RedisUtil.getAndDelete(CODE_KEY)).thenThrow(new IllegalStateException("redis down"));

        assertEquals("系统繁忙，请稍后重试", service.resetPassword(EMAIL, "123456", "hashed"));
        verify(userService, never()).updatePassword(eq(user), eq("hashed"), anyBoolean());
    }
}
