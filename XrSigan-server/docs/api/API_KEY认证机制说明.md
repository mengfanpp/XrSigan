# API_KEY 认证机制说明

> 本文档说明是否需要在 API 接口中增加 API_KEY 认证机制，以及如何实现。

---

## 📋 当前 API 安全现状

### 现有认证方式

当前项目 API 使用 **JWT Token** 认证：

- ✅ **认证方式**：Bearer Token（`Authorization: Bearer <token>`）
- ✅ **获取方式**：通过 `/api/v1/auth/login` 登录获取 Token
- ✅ **适用场景**：移动端、前端应用、需要用户身份的场景
- ✅ **权限控制**：基于用户角色和权限的细粒度控制

### 当前架构

```
客户端 → 登录获取JWT Token → 携带Token调用API → 服务端验证Token → 权限检查 → 返回数据
```

---

## 🤔 是否需要 API_KEY？

### 需要 API_KEY 的场景

| 场景 | 说明 | 是否需要 |
| --- | --- | --- |
| **第三方系统集成** | 外部系统（如合作伙伴、供应商）需要调用API | ✅ **需要** |
| **服务间调用** | 微服务之间、系统内部服务调用 | ✅ **需要** |
| **API 开放平台** | 提供公开API给开发者使用 | ✅ **需要** |
| **自动化脚本** | 定时任务、数据同步脚本 | ✅ **需要** |
| **移动端/前端应用** | 用户登录后使用 | ❌ **不需要**（JWT已足够） |
| **内部管理系统** | 需要用户身份和权限 | ❌ **不需要**（JWT已足够） |

### 结论

**如果项目需要支持以下场景，建议增加 API_KEY 机制：**

1. ✅ 第三方系统集成（合作伙伴、供应商）
2. ✅ 服务间调用（微服务架构）
3. ✅ API 开放平台
4. ✅ 自动化脚本和定时任务
5. ✅ 需要按应用/客户端进行限流和统计

**如果只是移动端和前端应用使用，JWT 已经足够，不需要 API_KEY。**

---

## 🎯 API_KEY vs JWT 对比

| 特性 | API_KEY | JWT Token |
| --- | --- | --- |
| **适用场景** | 服务间调用、第三方集成 | 用户登录、移动端/前端 |
| **身份标识** | 应用/客户端标识 | 用户身份 |
| **权限控制** | 基于API_KEY的权限 | 基于用户角色和权限 |
| **过期机制** | 可配置（长期有效或定期轮换） | 短期有效（24小时） |
| **撤销机制** | 简单（删除或禁用KEY） | 需要黑名单机制 |
| **使用方式** | Header: `X-API-Key: <key>` | Header: `Authorization: Bearer <token>` |
| **安全性** | 中等（需要HTTPS） | 高（签名验证） |

---

## 🏗️ 实现方案

### 方案一：API_KEY + JWT 双认证（推荐）

**支持两种认证方式：**
- API_KEY：用于服务间调用、第三方集成
- JWT Token：用于用户登录场景

**认证优先级：**
1. 优先检查 API_KEY（如果存在）
2. 如果没有 API_KEY，检查 JWT Token
3. 两者都没有，返回 401

### 方案二：仅 API_KEY（不推荐）

完全替换 JWT，只使用 API_KEY。**不推荐**，因为：
- 失去了用户身份信息
- 无法进行基于用户的权限控制
- 不适合移动端和前端应用

---

## 💻 实现步骤

### 1. 数据库设计

创建 API_KEY 表：

```sql
-- API_KEY 表
CREATE TABLE api_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    key_name VARCHAR(100) NOT NULL,              -- KEY名称（如：第三方系统A）
    api_key VARCHAR(64) NOT NULL UNIQUE,          -- API密钥（32位十六进制字符串）
    api_secret VARCHAR(64),                       -- API密钥（可选，用于签名验证）
    status INTEGER NOT NULL DEFAULT 0,            -- 状态：0=启用，-10=禁用
    permissions TEXT,                              -- 权限列表（JSON格式，如：["user.read", "user.create"]）
    rate_limit INTEGER DEFAULT 1000,              -- 限流：每小时请求数
    expires_at TIMESTAMP,                          -- 过期时间（NULL表示永不过期）
    last_used_at TIMESTAMP,                       -- 最后使用时间
    created_by UUID REFERENCES users(id),        -- 创建人
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 索引
CREATE INDEX idx_api_keys_api_key ON api_keys(api_key);
CREATE INDEX idx_api_keys_status ON api_keys(status);
```

### 2. 创建实体类

```java
package com.appsbj.starter.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "api_keys")
@Data
public class ApiKey extends BaseObj {
    
    @Column(nullable = false, length = 100)
    private String keyName;
    
    @Column(nullable = false, unique = true, length = 64)
    private String apiKey;
    
    @Column(length = 64)
    private String apiSecret;
    
    @Column(columnDefinition = "TEXT")
    private String permissions; // JSON格式的权限列表
    
    @Column(name = "rate_limit")
    private Integer rateLimit = 1000; // 每小时请求数
    
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
    
    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;
    
    @Column(name = "created_by")
    private UUID createdBy;
    
    /**
     * 检查是否过期
     */
    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
    }
    
    /**
     * 检查是否启用
     */
    public boolean isEnabled() {
        return getStatus() != null && getStatus() == BaseObj.ENABLED;
    }
}
```

### 3. 创建 Repository

```java
package com.appsbj.starter.repository;

import com.appsbj.starter.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {
    
    Optional<ApiKey> findByApiKey(String apiKey);
    
    Optional<ApiKey> findByApiKeyAndStatus(String apiKey, Integer status);
}
```

### 4. 创建 API_KEY 认证过滤器

```java
package com.appsbj.starter.config;

import com.appsbj.starter.entity.ApiKey;
import com.appsbj.starter.repository.ApiKeyRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * API_KEY 认证过滤器
 * 从请求头中提取 API_KEY 并验证
 */
@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {
    
    private static final Logger logger = LoggerFactory.getLogger(ApiKeyAuthenticationFilter.class);
    
    private static final String API_KEY_HEADER = "X-API-Key";
    
    @Autowired
    private ApiKeyRepository apiKeyRepository;
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                   HttpServletResponse response, 
                                   FilterChain filterChain) throws ServletException, IOException {
        
        // 只处理 /api/** 路径
        if (!request.getRequestURI().startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        // 跳过认证接口（登录接口不需要API_KEY）
        if (request.getRequestURI().startsWith("/api/v1/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        try {
            String apiKey = getApiKeyFromRequest(request);
            
            if (StringUtils.hasText(apiKey)) {
                // 验证 API_KEY
                ApiKey key = apiKeyRepository.findByApiKeyAndStatus(apiKey, 0)
                    .orElse(null);
                
                if (key != null && key.isEnabled() && !key.isExpired()) {
                    // 更新最后使用时间
                    key.setLastUsedAt(LocalDateTime.now());
                    apiKeyRepository.save(key);
                    
                    // 创建认证对象（使用API_KEY作为身份）
                    List<SimpleGrantedAuthority> authorities = parsePermissions(key.getPermissions());
                    Authentication authentication = new UsernamePasswordAuthenticationToken(
                        "API_KEY:" + key.getKeyName(),
                        null,
                        authorities
                    );
                    
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    
                    logger.debug("API_KEY认证成功: {}", key.getKeyName());
                } else {
                    logger.warn("API_KEY无效或已过期: {}", apiKey);
                }
            }
        } catch (Exception e) {
            logger.error("API_KEY认证失败: {}", e.getMessage());
            // 不抛出异常，继续执行过滤器链，让JWT过滤器处理
        }
        
        filterChain.doFilter(request, response);
    }
    
    /**
     * 从请求头中提取 API_KEY
     */
    private String getApiKeyFromRequest(HttpServletRequest request) {
        String apiKey = request.getHeader(API_KEY_HEADER);
        if (!StringUtils.hasText(apiKey)) {
            // 也支持从 Authorization header 中获取（兼容性）
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("ApiKey ")) {
                apiKey = authHeader.substring(7);
            }
        }
        return apiKey;
    }
    
    /**
     * 解析权限列表
     */
    private List<SimpleGrantedAuthority> parsePermissions(String permissions) {
        if (permissions == null || permissions.trim().isEmpty()) {
            return Collections.emptyList();
        }
        
        try {
            // 假设权限是JSON数组格式：["user.read", "user.create"]
            // 这里简化处理，实际可以使用JSON解析
            return Stream.of(permissions.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
        } catch (Exception e) {
            logger.warn("解析权限失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
```

### 5. 配置 SecurityConfig

在 `SecurityConfig` 中添加 API_KEY 过滤器：

```java
@Autowired(required = false)
private ApiKeyAuthenticationFilter apiKeyAuthenticationFilter;

@Bean
@Order(1)
public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
    http
        .securityMatcher("/api/**")
        .authorizeHttpRequests(authz -> authz
            .requestMatchers("/api/v1/auth/**").permitAll()
            .anyRequest().authenticated()
        )
        .sessionManagement(session -> session
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        )
        .csrf(csrf -> csrf.disable());
    
    // 先添加 API_KEY 过滤器（优先级高于JWT）
    if (apiKeyAuthenticationFilter != null) {
        http.addFilterBefore(apiKeyAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
    
    // 再添加 JWT 认证过滤器
    if (jwtAuthenticationFilter != null) {
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
    
    // ... 其他配置
    return http.build();
}
```

### 6. 创建 API_KEY 管理服务

```java
package com.appsbj.starter.service;

import com.appsbj.starter.entity.ApiKey;
import com.appsbj.starter.repository.ApiKeyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ApiKeyService {
    
    private static final Logger logger = LoggerFactory.getLogger(ApiKeyService.class);
    
    @Autowired
    private ApiKeyRepository apiKeyRepository;
    
    /**
     * 生成 API_KEY（32位十六进制字符串）
     */
    public String generateApiKey() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
    
    /**
     * 创建 API_KEY
     */
    @Transactional
    public ApiKey createApiKey(String keyName, String permissions, Integer rateLimit, LocalDateTime expiresAt, UUID createdBy) {
        ApiKey apiKey = new ApiKey();
        apiKey.setKeyName(keyName);
        apiKey.setApiKey(generateApiKey());
        apiKey.setPermissions(permissions);
        apiKey.setRateLimit(rateLimit != null ? rateLimit : 1000);
        apiKey.setExpiresAt(expiresAt);
        apiKey.setCreatedBy(createdBy);
        apiKey.setStatus(0); // 启用
        
        ApiKey saved = apiKeyRepository.save(apiKey);
        logger.info("创建API_KEY成功: {} - {}", keyName, saved.getApiKey());
        return saved;
    }
    
    /**
     * 禁用 API_KEY
     */
    @Transactional
    public void disableApiKey(UUID id) {
        ApiKey apiKey = apiKeyRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("API_KEY不存在"));
        apiKey.setStatus(-10); // 禁用
        apiKeyRepository.save(apiKey);
        logger.info("禁用API_KEY: {}", apiKey.getKeyName());
    }
    
    /**
     * 删除 API_KEY
     */
    @Transactional
    public void deleteApiKey(UUID id) {
        apiKeyRepository.deleteById(id);
        logger.info("删除API_KEY: {}", id);
    }
    
    /**
     * 获取所有 API_KEY
     */
    public List<ApiKey> findAll() {
        return apiKeyRepository.findAll();
    }
    
    /**
     * 根据ID获取 API_KEY
     */
    public ApiKey findById(UUID id) {
        return apiKeyRepository.findById(id).orElse(null);
    }
}
```

### 7. 创建管理 Controller（可选）

```java
package com.appsbj.starter.controller.admin;

import com.appsbj.starter.dto.ApiResponse;
import com.appsbj.starter.entity.ApiKey;
import com.appsbj.starter.service.ApiKeyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(BaseAdminController.ADMIN_BASE_PATH + "/api-keys")
@PreAuthorize("hasRole('ADMIN')")
public class ApiKeyController extends BaseAdminController {
    
    @Autowired
    private ApiKeyService apiKeyService;
    
    /**
     * 创建 API_KEY
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ApiKey>> create(@RequestBody CreateApiKeyRequest request) {
        // 获取当前用户ID
        UUID createdBy = getCurrentUserId();
        
        ApiKey apiKey = apiKeyService.createApiKey(
            request.getKeyName(),
            request.getPermissions(),
            request.getRateLimit(),
            request.getExpiresAt(),
            createdBy
        );
        
        return ResponseEntity.ok(ApiResponse.success("创建成功", apiKey));
    }
    
    /**
     * 获取所有 API_KEY
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ApiKey>>> list() {
        List<ApiKey> apiKeys = apiKeyService.findAll();
        return ResponseEntity.ok(ApiResponse.success("获取成功", apiKeys));
    }
    
    /**
     * 禁用 API_KEY
     */
    @PostMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<Void>> disable(@PathVariable UUID id) {
        apiKeyService.disableApiKey(id);
        return ResponseEntity.ok(ApiResponse.success("禁用成功", null));
    }
    
    /**
     * 删除 API_KEY
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        apiKeyService.deleteApiKey(id);
        return ResponseEntity.ok(ApiResponse.success("删除成功", null));
    }
}
```

---

## 🔒 安全建议

### 1. API_KEY 生成

- ✅ 使用加密安全的随机数生成器（`SecureRandom`）
- ✅ 长度至少 32 位（16字节）
- ✅ 使用十六进制或 Base64 编码

### 2. API_KEY 存储

- ✅ 数据库中存储哈希值（类似密码存储）
- ✅ 创建时返回完整 KEY，之后不再显示
- ✅ 支持 KEY 轮换机制

### 3. API_KEY 使用

- ✅ 必须使用 HTTPS 传输
- ✅ 支持 IP 白名单限制
- ✅ 支持限流（按 KEY 限制请求频率）
- ✅ 记录使用日志（便于审计）

### 4. 权限控制

- ✅ 每个 API_KEY 配置最小权限
- ✅ 支持权限范围限制（只读、读写等）
- ✅ 定期审查和更新权限

---

## 📊 使用示例

### 客户端调用示例

```bash
# 使用 API_KEY 调用 API
curl -H "X-API-Key: your-api-key-here" \
     http://localhost:8086/api/v1/users/me

# 或使用 Authorization header（兼容性）
curl -H "Authorization: ApiKey your-api-key-here" \
     http://localhost:8086/api/v1/users/me
```

### Java 客户端示例

```java
RestTemplate restTemplate = new RestTemplate();
HttpHeaders headers = new HttpHeaders();
headers.set("X-API-Key", "your-api-key-here");
HttpEntity<String> entity = new HttpEntity<>(headers);

ResponseEntity<String> response = restTemplate.exchange(
    "http://localhost:8086/api/v1/users/me",
    HttpMethod.GET,
    entity,
    String.class
);
```

---

## ✅ 总结

### 是否需要 API_KEY？

**需要的情况：**
- ✅ 第三方系统集成
- ✅ 服务间调用
- ✅ API 开放平台
- ✅ 自动化脚本

**不需要的情况：**
- ❌ 仅移动端/前端应用
- ❌ 仅内部管理系统

### 推荐方案

**双认证机制（API_KEY + JWT）：**
- API_KEY：用于服务间调用、第三方集成
- JWT Token：用于用户登录场景
- 两者可以共存，根据请求头自动选择

这样既保持了 JWT 的用户身份认证能力，又增加了 API_KEY 的服务间调用能力，满足不同场景的需求。

---

## 📚 相关文档

- [JWT Token 说明](JWT%20Token%20说明.md)
- [移动端支持说明](移动端支持说明.md)
- [API 响应格式说明](API%20响应格式说明.md)

