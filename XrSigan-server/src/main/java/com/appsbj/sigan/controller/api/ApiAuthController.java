package com.appsbj.sigan.controller.api;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.dto.ForgotPasswordRequest;
import com.appsbj.sigan.dto.LoginRequest;
import com.appsbj.sigan.dto.LoginResponse;
import com.appsbj.sigan.dto.RefreshTokenRequest;
import com.appsbj.sigan.dto.SendVerificationCodeRequest;
import com.appsbj.sigan.dto.UserInfoDto;
import com.appsbj.sigan.security.jwt.JwtUtil;
import com.appsbj.sigan.security.security.LoginProtectionChannel;
import com.appsbj.sigan.security.security.LoginProtectionService;
import com.appsbj.sigan.security.session.AuthCookies;
import com.appsbj.sigan.security.session.AuthTokenPair;
import com.appsbj.sigan.security.session.AuthTokenService;
import com.appsbj.sigan.security.session.SingleSessionService;
import com.appsbj.sigan.service.ApiCaptchaService;
import com.appsbj.sigan.service.ForgotPasswordService;
import com.appsbj.sigan.service.PasswordPolicyService;
import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API 认证控制器（JWT 登录 / 刷新 / 验证码 / 忘记密码）
 */
@RestController
@RequestMapping("/api/v1/auth")
public class ApiAuthController {

    private static final Logger logger = LoggerFactory.getLogger(ApiAuthController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuthTokenService authTokenService;

    @Autowired
    private LoginProtectionService loginProtectionService;

    @Autowired
    private ApiCaptchaService apiCaptchaService;

    @Autowired
    private ForgotPasswordService forgotPasswordService;

    @Autowired
    private PasswordPolicyService passwordPolicyService;

    @Value("${jwt.expiration}")
    private Long tokenExpiration;

    @Value("${jwt.refresh-expiration:604800000}")
    private Long refreshExpiration;

    @PostMapping(value = "/login", consumes = "application/json", produces = "application/json")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest,
            jakarta.servlet.http.HttpServletResponse httpResponse) {
        try {
            if (apiCaptchaService.isCaptchaEnabled()) {
                if (!apiCaptchaService.validate(request.getCaptchaId(), request.getCaptcha())) {
                    return ResponseEntity.ok(ApiResponse.error("验证码错误，请重新输入"));
                }
            }

            if (loginProtectionService.isAccountLocked(LoginProtectionChannel.API, request.getUsername())) {
                logger.warn("API登录失败：账户已锁定 - {}", request.getUsername());
                return ResponseEntity.ok(ApiResponse.error("登录失败次数过多，账户已锁定，请稍后再试"));
            }

            User user = userService.findByUsername(request.getUsername());
            if (user == null) {
                logger.warn("登录失败：用户不存在 - {}", request.getUsername());
                loginProtectionService.recordLoginFailure(LoginProtectionChannel.API, request.getUsername());
                return ResponseEntity.ok(ApiResponse.error("用户名或密码错误"));
            }

            if (!userService.checkPassword(user, request.getPassword())) {
                logger.warn("登录失败：密码错误 - {}", request.getUsername());
                loginProtectionService.recordLoginFailure(LoginProtectionChannel.API, request.getUsername());
                return ResponseEntity.ok(ApiResponse.error("用户名或密码错误"));
            }

            if (user.isDisabled()) {
                logger.warn("登录失败：用户已禁用 - {}", request.getUsername());
                return ResponseEntity.ok(ApiResponse.error("用户已被禁用，请联系管理员"));
            }

            AuthTokenPair tokens = authTokenService.issue(user.getUsername());
            Long expiresIn = tokenExpiration / 1000;
            userService.fillOrganizationNames(java.util.Collections.singletonList(user));
            UserInfoDto userInfo = UserInfoDto.from(user);
            LoginResponse loginResponse = new LoginResponse(
                    tokens.getAccessToken(), tokens.getRefreshToken(), userInfo, expiresIn);

            loginProtectionService.clearLoginFailure(request.getUsername());
            AuthCookies.write(httpRequest, httpResponse,
                    tokens.getAccessToken(), tokens.getRefreshToken(),
                    expiresIn, refreshExpiration / 1000);
            logger.info("用户登录成功 - {}", request.getUsername());
            return ResponseEntity.ok(ApiResponse.success("登录成功", loginResponse));

        } catch (Exception e) {
            logger.error("登录异常: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.error("登录失败：" + e.getMessage()));
        }
    }

    @GetMapping("/captcha")
    public ResponseEntity<ApiResponse<Map<String, Object>>> captcha() {
        if (!apiCaptchaService.isCaptchaEnabled()) {
            return ResponseEntity.ok(ApiResponse.error("验证码未启用"));
        }
        try {
            ApiCaptchaService.CaptchaChallenge challenge = apiCaptchaService.generate();
            if (challenge == null || challenge.image() == null) {
                return ResponseEntity.ok(ApiResponse.error("生成验证码失败"));
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(challenge.image(), "jpg", baos);
            String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("captchaId", challenge.captchaId());
            data.put("imageBase64", "data:image/jpeg;base64," + base64);
            data.put("expiresIn", challenge.expiresIn());
            return ResponseEntity.ok(ApiResponse.success("获取成功", data));
        } catch (Exception e) {
            logger.error("生成 API 验证码失败", e);
            return ResponseEntity.ok(ApiResponse.error("生成验证码失败"));
        }
    }

    @GetMapping("/password-policy")
    public ResponseEntity<ApiResponse<Map<String, Object>>> passwordPolicy() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("passwordHint", passwordPolicyService.getPasswordHint());
        data.put("passwordMinLength", passwordPolicyService.getPasswordMinLength());
        data.put("rule", passwordPolicyService.getPasswordRule());
        return ResponseEntity.ok(ApiResponse.success("获取成功", data));
    }

    @PostMapping(value = "/forgot-password/send-code", consumes = "application/json", produces = "application/json")
    public ResponseEntity<ApiResponse<Void>> sendForgotPasswordCode(
            @Valid @RequestBody SendVerificationCodeRequest request) {
        String result = forgotPasswordService.sendVerificationCode(request.getEmail());
        if (result != null && result.contains("已发送")) {
            return ResponseEntity.ok(ApiResponse.success(result, null));
        }
        return ResponseEntity.ok(ApiResponse.error(result != null ? result : "发送失败"));
    }

    @PostMapping(value = "/forgot-password/reset", consumes = "application/json", produces = "application/json")
    public ResponseEntity<ApiResponse<Void>> resetForgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        if (!StringUtils.hasText(request.getConfirmPassword())
                || !request.getConfirmPassword().equals(request.getNewPassword())) {
            return ResponseEntity.ok(ApiResponse.error("两次输入的密码不一致"));
        }
        String result = forgotPasswordService.resetPassword(
                request.getEmail(), request.getVerificationCode(), request.getNewPassword());
        if (result != null && result.contains("成功")) {
            return ResponseEntity.ok(ApiResponse.success(result, null));
        }
        return ResponseEntity.ok(ApiResponse.error(result != null ? result : "重置失败"));
    }

    @PostMapping(value = "/refresh", produces = "application/json")
    public ResponseEntity<ApiResponse<LoginResponse>> refreshToken(
            @RequestBody(required = false) RefreshTokenRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest,
            jakarta.servlet.http.HttpServletResponse httpResponse) {
        try {
            String refreshToken = request != null ? request.getRefreshToken() : null;
            if (!StringUtils.hasText(refreshToken)) {
                refreshToken = AuthCookies.read(httpRequest, AuthCookies.REFRESH);
            }
            if (!StringUtils.hasText(refreshToken)) {
                return ResponseEntity.ok(ApiResponse.error("Refresh Token不能为空"));
            }

            if (!jwtUtil.validateToken(refreshToken)) {
                logger.warn("Refresh Token无效或已过期");
                return ResponseEntity.ok(ApiResponse.error("Refresh Token无效或已过期，请重新登录"));
            }

            if (!jwtUtil.isRefreshToken(refreshToken)) {
                logger.warn("Token类型错误，不是Refresh Token");
                return ResponseEntity.ok(ApiResponse.error("Token类型错误"));
            }

            String username = jwtUtil.getUsernameFromToken(refreshToken);

            User user = userService.findByUsername(username);
            if (user == null) {
                logger.warn("用户不存在 - {}", username);
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }

            if (user.isDisabled()) {
                logger.warn("用户已禁用 - {}", username);
                return ResponseEntity.ok(ApiResponse.error("用户已被禁用"));
            }

            java.util.Optional<AuthTokenPair> refreshed = authTokenService.refresh(username, refreshToken);
            if (refreshed.isEmpty()) {
                return ResponseEntity.ok(ApiResponse.error(
                        "账号已在其他设备登录，请重新登录", SingleSessionService.KICKED_OUT_ERROR_CODE));
            }

            Long expiresIn = tokenExpiration / 1000;
            userService.fillOrganizationNames(java.util.Collections.singletonList(user));
            UserInfoDto userInfo = UserInfoDto.from(user);
            AuthTokenPair tokens = refreshed.get();
            LoginResponse loginResponse = new LoginResponse(
                    tokens.getAccessToken(), tokens.getRefreshToken(), userInfo, expiresIn);

            AuthCookies.write(httpRequest, httpResponse,
                    tokens.getAccessToken(), tokens.getRefreshToken(),
                    expiresIn, refreshExpiration / 1000);
            logger.info("Token刷新成功 - {}", username);
            return ResponseEntity.ok(ApiResponse.success("Token刷新成功", loginResponse));

        } catch (Exception e) {
            logger.error("刷新Token异常: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.error("刷新Token失败"));
        }
    }

    @PostMapping(value = "/logout", consumes = "application/json", produces = "application/json")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestBody(required = false) RefreshTokenRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest,
            jakarta.servlet.http.HttpServletResponse httpResponse) {
        String refreshToken = request != null ? request.getRefreshToken() : null;
        String accessToken = request != null ? request.getAccessToken() : null;
        if (!StringUtils.hasText(accessToken)) {
            String authorization = httpRequest.getHeader("Authorization");
            if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
                accessToken = authorization.substring("Bearer ".length()).trim();
            }
        }
        if (!StringUtils.hasText(accessToken)) {
            accessToken = AuthCookies.read(httpRequest, AuthCookies.ACCESS);
        }
        if (!StringUtils.hasText(refreshToken)) {
            refreshToken = AuthCookies.read(httpRequest, AuthCookies.REFRESH);
        }
        if (StringUtils.hasText(refreshToken) || StringUtils.hasText(accessToken)) {
            authTokenService.revoke(refreshToken, accessToken);
        }
        AuthCookies.clear(httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success("已退出登录", null));
    }

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<Boolean>> validateToken(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        try {
            if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
                return ResponseEntity.ok(ApiResponse.error("未提供 Token", "Unauthorized"));
            }
            String jwt = authorization.substring("Bearer ".length()).trim();
            if (!StringUtils.hasText(jwt)
                    || !jwtUtil.validateToken(jwt)
                    || Boolean.TRUE.equals(jwtUtil.isRefreshToken(jwt))
                    || !authTokenService.validateAccessTokenSession(jwt)) {
                return ResponseEntity.ok(ApiResponse.error("Token无效或已过期", "Unauthorized"));
            }
            return ResponseEntity.ok(ApiResponse.success("Token有效", true));
        } catch (Exception e) {
            logger.warn("校验Token失败: {}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error("Token无效或已过期", "Unauthorized"));
        }
    }
}
