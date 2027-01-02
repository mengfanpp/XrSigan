package com.appsbj.sigan.config;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.cms.config.CmsModuleProperties;
import com.appsbj.sigan.security.account.AccountStatusConstants;
import com.appsbj.sigan.security.jwt.JwtAuthenticationFilter;
import com.appsbj.sigan.security.permission.PermissionFilter;
import com.appsbj.sigan.security.security.LoginProtectionFilter;
import com.appsbj.sigan.security.security.PasswordExpirationFilter;
import com.appsbj.sigan.security.session.SingleSessionService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.util.StringUtils;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.appsbj.sigan.security.password.EnhancedPasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.web.cors.CorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * Spring Security：API 使用 JWT；官网门户与静态资源走精简的公开链。
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger logger = LoggerFactory.getLogger(SecurityConfig.class);
    private static final ObjectMapper objectMapper = JsonMapper.shared();

    @Autowired(required = false)
    private PermissionFilter permissionFilter;

    @Autowired(required = false)
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired(required = false)
    private CorsConfigurationSource corsConfigurationSource;

    @Autowired(required = false)
    private LoginProtectionFilter loginProtectionFilter;

    @Autowired(required = false)
    private PasswordExpirationFilter passwordExpirationFilter;

    @Autowired
    private CmsModuleProperties cmsModuleProperties;

    @Value("${app.admin.console-public-url:}")
    private String consolePublicUrl;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new EnhancedPasswordEncoder();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        boolean cmsEnabled = cmsModuleProperties.isEnabled();
        http
            .securityMatcher("/api/**")
            .authorizeHttpRequests(authz -> {
                authz.dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                    .requestMatchers("/api/v1/auth/**").permitAll()
                    .requestMatchers("/api/v1/public/**").permitAll()
                    .requestMatchers("/api/v1/terms-rules/**").permitAll();
                if (cmsEnabled) {
                    authz.requestMatchers("/api/v1/cms/**").permitAll();
                }
                authz.requestMatchers("/api/v1/regions/**").permitAll()
                    .anyRequest().authenticated();
            })
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .securityContext(securityContext -> securityContext
                .securityContextRepository(new RequestAttributeSecurityContextRepository())
                .requireExplicitSave(false)
            )
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers
                .contentTypeOptions(contentType -> {})
                .frameOptions(frame -> frame.deny())
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'none'; frame-ancestors 'none'; base-uri 'none'"))
            )
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(apiAuthenticationEntryPoint())
                .accessDeniedHandler(apiAccessDeniedHandler())
            );

        if (loginProtectionFilter != null) {
            http.addFilterBefore(loginProtectionFilter, UsernamePasswordAuthenticationFilter.class);
        }
        if (jwtAuthenticationFilter != null) {
            http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        }
        if (passwordExpirationFilter != null) {
            http.addFilterAfter(passwordExpirationFilter, JwtAuthenticationFilter.class);
        }
        if (corsConfigurationSource != null) {
            http.cors(cors -> cors.configurationSource(corsConfigurationSource));
        }
        if (permissionFilter != null) {
            http.addFilterAfter(permissionFilter, UsernamePasswordAuthenticationFilter.class);
        }

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        boolean cmsEnabled = cmsModuleProperties.isEnabled();
        http
            .authorizeHttpRequests(authz -> {
                authz.requestMatchers(
                        "/",
                        "/terms-rules/**",
                        "/.well-known/**",
                        "/error",
                        "/css/**", "/js/**", "/fonts/**", "/images/**",
                        "/files/**", "/favicon.ico",
                        "/swagger-ui/**", "/swagger-ui.html",
                        "/v3/api-docs/**", "/v3/api-docs",
                        "/swagger-resources/**", "/webjars/**").permitAll();
                if (cmsEnabled) {
                    authz.requestMatchers(
                            "/about", "/contact", "/faq", "/links", "/sitemap",
                            "/articles", "/articles/**",
                            "/page/**",
                            "/portal/**",
                            "/sitemap.xml").permitAll();
                }
                if (StringUtils.hasText(consolePublicUrl)) {
                    authz.requestMatchers("/console", "/console/**").permitAll();
                }
                authz.anyRequest().denyAll();
            })
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers
                .contentTypeOptions(contentType -> {})
                .frameOptions(frame -> frame.deny())
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; "
                                + "script-src 'self' 'unsafe-inline' https:; "
                                + "style-src 'self' 'unsafe-inline' https:; "
                                + "img-src 'self' data: https:; "
                                + "font-src 'self' data: https:; "
                                + "connect-src 'self' https:; "
                                + "frame-ancestors 'none'; "
                                + "base-uri 'self'; "
                                + "object-src 'none'"))
            )
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .logout(logout -> logout.disable());

        if (jwtAuthenticationFilter != null) {
            http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        }
        if (corsConfigurationSource != null) {
            http.cors(cors -> cors.configurationSource(corsConfigurationSource));
        }

        return http.build();
    }

    @Bean
    public AuthenticationEntryPoint apiAuthenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            try {
                boolean kicked = Boolean.TRUE.equals(
                        request.getAttribute(SingleSessionService.KICKED_OUT_ATTRIBUTE));
                boolean disabled = Boolean.TRUE.equals(
                        request.getAttribute(AccountStatusConstants.DISABLED_ATTRIBUTE));
                ApiResponse<?> apiResponse;
                if (disabled) {
                    apiResponse = ApiResponse.error(
                            AccountStatusConstants.DISABLED_MESSAGE,
                            AccountStatusConstants.DISABLED_ERROR_CODE);
                } else if (kicked) {
                    apiResponse = ApiResponse.error(
                            "账号已在其他设备登录，请重新登录",
                            SingleSessionService.KICKED_OUT_ERROR_CODE);
                } else {
                    apiResponse = ApiResponse.error("未登录或登录已过期，请重新登录", "Unauthorized");
                }
                response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
            } catch (IOException e) {
                logger.error("写入API 401响应失败", e);
            }
        };
    }

    @Bean
    public AccessDeniedHandler apiAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            logger.warn("API访问被拒绝 - 请求: {} {}, 异常: {}",
                    request.getMethod(), request.getRequestURI(),
                    accessDeniedException.getClass().getSimpleName());
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            try {
                ApiResponse<?> apiResponse = ApiResponse.error("访问被拒绝：没有权限执行此操作", "AccessDenied");
                response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
            } catch (IOException e) {
                logger.error("写入API错误响应失败", e);
            }
        };
    }
}
