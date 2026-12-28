# JWT Token 说明

## 🔐 什么是 JWT？

**JSON Web Token（JWT）** 是一种开放标准（RFC 7519），用于在各方之间以 JSON 对象形式安全地传递信息。JWT 具有以下特征：

- **自包含**：Token 内部包含了用户身份、权限、过期时间等声明（claims），无需查询数据库即可完成校验。
- **签名防篡改**：JWT 通过 HMAC 或 RSA/ECDSA 等算法签名，服务端可以验证 Token 是否被修改。
- **无状态**：服务器仅需校验签名和过期时间，无需保存会话状态，易于横向扩展。

JWT 的典型结构由三部分组成，使用 `.` 分隔：

```
header.payload.signature
```

| 部分 | 作用 | 示例 |
| --- | --- | --- |
| Header | 声明算法、类型 | `{"alg":"HS512","typ":"JWT"}` |
| Payload | 业务数据（claims） | `{"sub":"admin","exp":...,"roles":["ADMIN"]}` |
| Signature | 对前两部分签名 | `HMACSHA512(base64Url(header)+"."+base64Url(payload), secret)` |

Base64URL 编码使得整个 Token 可以在 URL / Header 中安全传输。

## 📋 什么是 Bearer Token？

`"tokenType": "Bearer"` 表示这是一个 **Bearer Token（承载令牌）**，这是 OAuth 2.0 和 JWT 认证中常用的 Token 类型。

## 🔑 Bearer 的含义

**Bearer** 在英文中的意思是"承载者"、"持有者"。在认证场景中，它表示：
- **谁持有这个Token，谁就有权限访问资源**
- Token本身包含了所有必要的认证信息
- 不需要额外的身份验证步骤

> ✅ 因此，`JWT + Bearer` 组合的核心是：后端签发一个自包含、可验证的令牌；客户端在后续请求中直接“携带”该令牌完成身份认证。

## 📝 使用方式

### 在HTTP请求头中使用

Bearer Token 需要在 HTTP 请求的 `Authorization` 头中携带，格式如下：

```
Authorization: Bearer <token>
```

**示例**：
```http
GET /api/v1/users/me HTTP/1.1
Host: localhost:8086
Authorization: Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsImlhdCI6MTc2Mzk1MjgwNywiZXhwIjoxNzY0MDM5MjA3fQ...
```

### 为什么需要 "Bearer" 前缀？

HTTP `Authorization` 头支持多种认证方案：
- `Basic` - 基本认证（用户名:密码的Base64编码）
- `Bearer` - 承载令牌认证（JWT Token）
- `Digest` - 摘要认证
- `OAuth` - OAuth认证

使用 `Bearer` 前缀告诉服务器：
1. 这是一个Token认证
2. Token类型是Bearer（不是Basic或其他）
3. 服务器应该按照Bearer Token的方式验证

## 🔍 实际应用示例

### 1. 登录获取Token

**请求**：
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}
```

**响应**：
```json
{
  "success": true,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzUxMiJ9...",
    "refreshToken": "eyJhbGciOiJIUzUxMiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": { ... }
  }
}
```

### 2. 使用Token访问API

**请求**：
```http
GET /api/v1/users/me
Authorization: Bearer eyJhbGciOiJIUzUxMiJ9...
```

**说明**：
- `tokenType: "Bearer"` 告诉客户端应该使用 `Bearer` 前缀
- 客户端在请求头中使用：`Authorization: Bearer <token>`
- 服务器识别 `Bearer` 前缀，提取Token并验证

## 💡 为什么返回 tokenType？

### 1. 标准化
- 符合 OAuth 2.0 标准
- 与主流API设计保持一致（如GitHub API、Google API等）

### 2. 灵活性
- 未来可能支持多种Token类型
- 客户端可以根据tokenType决定如何使用Token

### 3. 明确性
- 明确告诉客户端Token的使用方式
- 避免客户端猜测或硬编码

## 🔄 其他Token类型（参考）

虽然当前系统只使用Bearer Token，但了解其他类型有助于理解：

| Token类型 | 用途 | 示例 |
|-----------|------|------|
| **Bearer** | 最常见的Token类型，用于JWT、OAuth 2.0 | `Authorization: Bearer <token>` |
| **Basic** | HTTP基本认证 | `Authorization: Basic base64(username:password)` |
| **Digest** | HTTP摘要认证 | `Authorization: Digest username="admin", realm="..."` |
| **OAuth** | OAuth 1.0认证 | `Authorization: OAuth oauth_consumer_key="..."` |

## 📚 相关标准

- **RFC 6750**: OAuth 2.0 Bearer Token Usage
- **RFC 7519**: JSON Web Token (JWT)
- **RFC 7235**: HTTP Authentication

## ✅ 总结

- `"tokenType": "Bearer"` 表示这是一个Bearer Token
- 使用方式：在HTTP请求头中添加 `Authorization: Bearer <token>`
- 这是OAuth 2.0和JWT认证的标准做法
- 返回tokenType是为了标准化和明确性

## 🎯 实际使用

在客户端代码中：

```javascript
// 登录后保存Token
const token = response.data.data.token;
const tokenType = response.data.data.tokenType; // "Bearer"

// 调用API时使用
fetch('/api/v1/users/me', {
  headers: {
    'Authorization': `${tokenType} ${token}` // "Bearer eyJhbGciOiJIUzUxMiJ9..."
  }
});
```

**注意**：虽然tokenType是"Bearer"，但在实际使用中，很多客户端会直接硬编码 `Bearer` 前缀，这也是可以的。

---

## 🗄️ JWT Token 存储与生命周期

### 1. 服务器端：无状态验证
- **默认不落库**：Token 自包含用户信息、签发/过期时间，服务端只需持有签名密钥即可验证。
- **验证流程**：收到请求 → 解析 `Authorization` Header → 验签、校验过期时间 → 提取 claims，用于权限判断。
- **优点**：无需会话存储，支持水平扩展、减少数据库/缓存压力。

### 2. 客户端：自行保存

| 客户端形态 | 推荐存储 | 备注 |
| --- | --- | --- |
| Web（快速集成） | `localStorage` / `sessionStorage` | 易实现，注意 XSS 风险 |
| Web（更安全） | HttpOnly Cookie | 配合 CSRF 防护，防止脚本读取 |
| 小程序 | `wx.setStorageSync` | 官方推荐方式 |
| Android | `EncryptedSharedPreferences` / Keystore | 防止被恶意 App 读写 |
| iOS | Keychain | 系统级安全存储 |
| RN / Flutter | SecureStore / Keychain Plugin | 统一跨端方案 |

### 3. 何时需要服务端存储？

JWT 通常无需存储，但以下场景可以考虑“额外记录”：

1. **登出 / 黑名单**
   - 需求：用户退出后立即失效 Token。
   - 做法：将 Token（或其唯一 ID）写入 Redis 黑名单，校验时先检查黑名单。
2. **刷新历史 / 设备管理**
   - 需求：只允许 N 台设备同时登录，或手动注销指定设备。
   - 做法：记录 Refresh Token 的摘要、设备信息、过期时间。
3. **安全审计**
   - 需求：监管、取证或异常排查。
   - 做法：记录 token 生成、校验失败等事件（userId、IP、UA、时间戳）。

### 4. 安全与配置建议

- **过期策略**：Access Token 15–60 分钟；Refresh Token 7–30 天。
- **HTTPS 必须**：所有环境都推荐启用 TLS，避免 Token 被窃听。
- **最小化 claim**：只放必要信息，敏感数据需加密或避免放入。
- **定期轮换密钥**：对称密钥/HMAC 定期更新；如使用非对称算法可分阶段轮换公私钥。
- **刷新机制**：配套 Refresh Token，避免频繁登录；刷新时校验旧 Token、刷新日志/黑名单。

### 5. 示例：基础实现 vs. 增强实现

| 能力 | 基础（当前） | 需要时的增强措施 |
| --- | --- | --- |
| 登录/鉴权 | 仅生成 & 验证 JWT | ✅ |
| 登出立即失效 | 无（等待过期） | ➕ Redis 黑名单 |
| 查看在线设备 | 无 | ➕ 记录 Refresh Token |
| 审计/安全分析 | 无 | ➕ Token 审计表 |

如对安全合规有更高要求，可逐步引入黑名单、审计、设备管理等模块；否则默认无状态方案即可满足多数场景。

