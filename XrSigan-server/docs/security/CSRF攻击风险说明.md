# CSRF攻击风险说明

## 📖 什么是CSRF攻击？

**CSRF (Cross-Site Request Forgery)**，中文名：**跨站请求伪造**，是一种网络攻击方式。

### 攻击原理

CSRF攻击利用用户已登录的身份，在用户**不知情**的情况下，以用户的名义执行非预期的操作。

### 攻击流程

```
1. 用户登录了网站A（如：http://example.com）
   └─> 浏览器保存了Cookie/Session

2. 用户访问了恶意网站B（如：http://evil.com）
   └─> 网站B的页面包含一个隐藏的表单或请求

3. 恶意网站B自动向网站A发送请求
   └─> 浏览器自动携带Cookie/Session
   └─> 网站A认为这是用户的合法请求

4. 网站A执行了恶意操作
   └─> 如：删除数据、修改密码、转账等
```

---

## 🎯 攻击示例

### 示例1：删除数据攻击

假设你的系统有一个删除标签的接口：
```
POST /tags/123
DELETE /tags/123
```

**恶意网站的攻击代码**：
```html
<!-- 恶意网站 evil.com 的页面 -->
<html>
<body>
    <h1>点击领取奖品！</h1>
    
    <!-- 隐藏的表单，自动提交 -->
    <form id="evilForm" action="http://your-site.com/tags/123" method="POST">
        <input type="hidden" name="_method" value="DELETE">
    </form>
    
    <script>
        // 页面加载后自动提交表单
        document.getElementById('evilForm').submit();
    </script>
</body>
</html>
```

**攻击效果**：
- 如果用户已登录你的系统，访问恶意网站后
- 恶意网站会自动向你的系统发送删除请求
- 浏览器会携带用户的Cookie/Session
- **你的系统会删除ID为123的标签，用户完全不知情！**

---

### 示例2：修改密码攻击

```html
<!-- 恶意网站 -->
<form action="http://your-site.com/users/change-password" method="POST">
    <input type="hidden" name="newPassword" value="hacker123">
    <input type="hidden" name="confirmPassword" value="hacker123">
</form>
<script>document.forms[0].submit();</script>
```

**攻击效果**：用户的密码被恶意修改！

---

### 示例3：创建/修改数据攻击

```html
<!-- 恶意网站 -->
<form action="http://your-site.com/tags" method="POST">
    <input type="hidden" name="name" value="恶意标签">
    <input type="hidden" name="tagType" value="spam">
    <input type="hidden" name="description" value="这是恶意数据">
</form>
<script>document.forms[0].submit();</script>
```

**攻击效果**：在你的系统中创建恶意数据！

---

## ⚠️ 当前项目的风险

### 当前状态

在 `SecurityConfig.java` 中，CSRF保护被禁用了：

```java
.csrf(csrf -> csrf.disable()) // 暂时禁用CSRF以便测试
```

### 风险分析

**🔴 高风险操作**（如果CSRF未保护）：

1. **用户管理**
   - `POST /users` - 创建用户
   - `PUT /users/{id}` - 修改用户
   - `DELETE /users/{id}` - 删除用户
   - `PUT /users/{id}/status` - 启用/禁用用户

2. **角色管理**
   - `POST /roles` - 创建角色
   - `PUT /roles/{id}` - 修改角色权限
   - `DELETE /roles/{id}` - 删除角色

3. **标签管理**
   - `POST /tags` - 创建标签
   - `PUT /tags/{id}` - 修改标签
   - `DELETE /tags/{id}` - 删除标签

4. **审批流程**
   - `POST /processes` - 创建流程
   - `DELETE /processes/{id}` - 删除流程
   - `POST /processes/{id}/toggle-status` - 启用/禁用流程

5. **系统配置**
   - `POST /settings` - 修改系统配置
   - `DELETE /settings/{id}` - 删除配置

**攻击场景**：
- 管理员登录系统后，访问恶意网站
- 恶意网站可以：
  - 创建恶意用户
  - 删除重要数据
  - 修改系统配置
  - 禁用审批流程

---

## 🛡️ CSRF防护机制

### Spring Security的CSRF保护

Spring Security使用**CSRF Token**机制来防护：

1. **服务器生成Token**
   - 每次渲染表单时，服务器生成一个唯一的CSRF Token
   - Token存储在Session中

2. **表单携带Token**
   - 表单提交时，必须携带CSRF Token
   - Thymeleaf的`th:action`会自动添加Token

3. **服务器验证Token**
   - 服务器验证Token是否匹配
   - 如果不匹配，拒绝请求

### Thymeleaf自动处理

使用Thymeleaf时，`th:action`会自动添加CSRF Token：

```html
<!-- Thymeleaf会自动添加CSRF Token -->
<form th:action="@{/tags}" method="post">
    <!-- 自动添加：<input type="hidden" name="_csrf" value="..."> -->
    <input type="text" name="name">
    <button type="submit">提交</button>
</form>
```

---

## ✅ 如何正确启用CSRF保护

### 方案1：标准配置（推荐）

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, ...) throws Exception {
        http
            // ... 其他配置 ...
            .csrf(csrf -> csrf
                // 使用Cookie存储CSRF Token（支持前后端分离）
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                // API接口可以忽略CSRF（如果使用JWT认证）
                .ignoringRequestMatchers("/api/**")
            )
            // ... 其他配置 ...
    }
}
```

### 方案2：Session存储（传统Web应用）

```java
.csrf(csrf -> csrf
    .csrfTokenRepository(HttpSessionCsrfTokenRepository())
)
```

### 方案3：自定义Token存储

```java
@Bean
public CsrfTokenRepository csrfTokenRepository() {
    HttpSessionCsrfTokenRepository repository = new HttpSessionCsrfTokenRepository();
    repository.setHeaderName("X-CSRF-TOKEN");
    return repository;
}

.csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository()))
```

---

## 🔧 当前项目的修复建议

### 步骤1：启用CSRF保护

修改 `SecurityConfig.java`：

```java
.csrf(csrf -> csrf
    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
    // 如果需要，可以忽略某些路径
    // .ignoringRequestMatchers("/api/**", "/webhook/**")
)
```

### 步骤2：确保表单使用th:action

检查所有表单是否使用`th:action`：

```html
<!-- ✅ 正确：会自动添加CSRF Token -->
<form th:action="@{/tags}" method="post">

<!-- ❌ 错误：不会添加CSRF Token -->
<form action="/tags" method="post">
```

### 步骤3：AJAX请求需要手动添加Token

如果使用AJAX，需要手动添加CSRF Token：

```javascript
// 从Cookie或Meta标签获取Token
function getCsrfToken() {
    return document.querySelector('meta[name="_csrf"]').content;
}

// AJAX请求时添加Token
fetch('/tags', {
    method: 'POST',
    headers: {
        'X-CSRF-TOKEN': getCsrfToken(),
        'Content-Type': 'application/json'
    },
    body: JSON.stringify(data)
});
```

### 步骤4：在HTML头部添加Meta标签（可选）

在`layout.html`中添加：

```html
<meta name="_csrf" th:content="${_csrf.token}"/>
<meta name="_csrf_header" th:content="${_csrf.headerName}"/>
```

---

## 📊 风险评估

### 当前风险等级：🔴 **高**

**原因**：
- CSRF保护被禁用
- 所有POST/PUT/DELETE请求都暴露在CSRF攻击风险下
- 恶意网站可以执行任意操作

### 启用CSRF后的风险等级：🟢 **低**

**原因**：
- 所有表单请求都需要CSRF Token
- 恶意网站无法获取Token（同源策略保护）
- 攻击请求会被拒绝

---

## 🎓 总结

### CSRF攻击的本质

**利用用户的身份，执行用户不知道的操作**

### 防护原则

1. **验证请求来源**：CSRF Token确保请求来自你的网站
2. **同源策略**：浏览器限制跨域请求，但表单提交不受限制
3. **Token验证**：服务器验证Token，确保请求合法性

### 最佳实践

1. ✅ **生产环境必须启用CSRF保护**
2. ✅ **使用HTTPS**（防止Token被窃取）
3. ✅ **表单使用th:action**（自动添加Token）
4. ✅ **AJAX请求手动添加Token**
5. ✅ **敏感操作二次确认**（如删除、修改密码）

### 当前项目建议

**立即修复**：
- 启用CSRF保护
- 检查所有表单是否使用`th:action`
- 测试所有POST/PUT/DELETE请求

**长期改进**：
- 考虑使用JWT Token替代Session（API接口）
- 添加操作日志和审计
- 敏感操作添加二次确认

---

## 📚 参考资源

- [OWASP CSRF Prevention Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html)
- [Spring Security CSRF Protection](https://docs.spring.io/spring-security/reference/features/exploits/csrf.html)
- [Thymeleaf CSRF Support](https://www.thymeleaf.org/doc/articles/springsecurity.html)

