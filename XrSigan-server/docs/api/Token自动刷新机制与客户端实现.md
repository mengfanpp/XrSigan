# Token自动刷新机制与客户端实现

> 本文从原理、服务端职责到多端示例全链路覆盖来说明Token自动刷新机制。

---

## 1. 工作原理

### 1.1 双 Token 机制

| 类型 | 作用 | 有效期建议 |
| --- | --- | --- |
| **Access Token** | 每次 API 调用必带，承载用户身份 | 15–60 分钟 |
| **Refresh Token** | 用于换取新的 Access Token | 7–30 天 |

### 1.2 刷新流程

```
1. 客户端检测到 Access Token 即将过期 / 请求返回 401
2. 携带 Refresh Token 调用刷新接口
3. 服务端验证 Refresh Token → 生成新的 Token 对
4. 客户端更新本地存储，重试原请求
```

---

## 2. 服务端实现要点

1. **登录接口**：一次返回 Access Token + Refresh Token。
2. **刷新接口**：`POST /api/v1/auth/refresh`，验证 Refresh Token（签名、过期、黑名单等）。
3. **可选：黑名单/设备管理**  
   - 登出时将 Refresh Token 加入黑名单（Redis），实现“立即失效”。  
   - 限制单用户设备数量时，记录 Refresh Token 信息。
4. **审计日志（可选）**：记录 Token 生成/刷新/撤销事件。

> 当前项目仅生成并验证 JWT，不存储 Token；可按需拓展黑名单或审计模块。

---

## 3. 客户端实现要点

1. **安全存储**：Access/Refresh Token 放在安全区域（HttpOnly Cookie、Keychain、EncryptedSharedPreferences 等）。
2. **过期检测**：发起请求前检查 `expiresAt`，或在 401 时触发刷新。
3. **刷新节流**：同一时间只发起一个刷新请求，其余请求等待结果。
4. **失败处理**：若 Refresh Token 也失效，清除本地 Token，跳转登录。

---

## 4. 实现步骤（服务端 & 客户端）

### 服务端
- ✅ 登录时生成 Refresh Token
- ✅ `POST /auth/refresh` 接口
- ✅ 可选：Token 黑名单 / 审计 / 设备列表

### 客户端
- ✅ 存储 Access / Refresh Token 与过期时间
- ✅ 请求拦截器：自动附带 Token、捕获 401
- ✅ 自动刷新逻辑 + 并发控制
- ✅ 异常处理（跳转登录、提示）

---

## 5. 最佳实践

1. **提前刷新**：在 Access Token 过期前 5–10 分钟刷新，避免请求失败。
2. **单次刷新**：借助 Promise/队列，只允许一个刷新流程；其他请求等待。
3. **安全传输**：生产环境必须使用 HTTPS。
4. **Refresh Token 保护**：存储在更安全的位置（HttpOnly Cookie、Keychain）；若前端需要，Refresh Token 仅在刷新接口中使用。
5. **错误码约定**：刷新接口返回明确的错误码（如 `REFRESH_TOKEN_EXPIRED`）方便前端区分。

---

## 6. 客户端示例代码

### 6.1 微信小程序

```javascript
// utils/api.js
const API_BASE_URL = 'https://your-domain.com/api/v1';
let isRefreshing = false;
let refreshSubscribers = [];

function subscribeTokenRefresh(cb) {
  refreshSubscribers.push(cb);
}
function onTokenRefreshed(token) {
  refreshSubscribers.forEach(cb => cb(token));
  refreshSubscribers = [];
}

function refreshToken() {
  return new Promise((resolve, reject) => {
    const refreshToken = wx.getStorageSync('refreshToken');
    if (!refreshToken) return reject(new Error('Refresh Token不存在'));

    wx.request({
      url: `${API_BASE_URL}/auth/refresh`,
      method: 'POST',
      data: { refreshToken },
      success: (res) => {
        if (res.data.success) {
          const { token, refreshToken: newRefreshToken, expiresIn } = res.data.data;
          wx.setStorageSync('token', token);
          wx.setStorageSync('refreshToken', newRefreshToken);
          wx.setStorageSync('tokenExpiresAt', Date.now() + expiresIn * 1000);
          resolve(token);
        } else {
          clearTokens();
          wx.redirectTo({ url: '/pages/login/login' });
          reject(new Error('Refresh Token已过期'));
        }
      },
      fail: reject
    });
  });
}

function clearTokens() {
  wx.removeStorageSync('token');
  wx.removeStorageSync('refreshToken');
  wx.removeStorageSync('tokenExpiresAt');
}

function isTokenExpiringSoon() {
  const expiresAt = wx.getStorageSync('tokenExpiresAt');
  if (!expiresAt) return true;
  return Date.now() >= expiresAt - 10 * 60 * 1000;
}

function request(options) {
  return new Promise((resolve, reject) => {
    const doRequest = (token) => {
      options.header = options.header || {};
      if (token) options.header['Authorization'] = `Bearer ${token}`;
      options.url = `${API_BASE_URL}${options.url}`;
      wx.request({
        ...options,
        success: (res) => {
          if (res.statusCode === 401) {
            handle401(options).then(resolve).catch(reject);
          } else {
            resolve(res);
          }
        },
        fail: reject
      });
    };

    if (isTokenExpiringSoon()) {
      if (isRefreshing) {
        subscribeTokenRefresh((newToken) => doRequest(newToken));
      } else {
        isRefreshing = true;
        refreshToken()
          .then((newToken) => {
            isRefreshing = false;
            onTokenRefreshed(newToken);
            doRequest(newToken);
          })
          .catch((err) => {
            isRefreshing = false;
            reject(err);
          });
      }
    } else {
      const token = wx.getStorageSync('token');
      doRequest(token);
    }
  });
}

function handle401(options) {
  return new Promise((resolve, reject) => {
    if (isRefreshing) {
      subscribeTokenRefresh((newToken) => {
        options.header['Authorization'] = `Bearer ${newToken}`;
        wx.request({ ...options, success: resolve, fail: reject });
      });
    } else {
      isRefreshing = true;
      refreshToken()
        .then((newToken) => {
          isRefreshing = false;
          onTokenRefreshed(newToken);
          options.header['Authorization'] = `Bearer ${newToken}`;
          wx.request({ ...options, success: resolve, fail: reject });
        })
        .catch((err) => {
          isRefreshing = false;
          reject(err);
        });
    }
  });
}

module.exports = { request };
```

### 6.2 Android（Kotlin + Retrofit）

```kotlin
class TokenManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
    var isRefreshing = false
    private val refreshSubscribers = mutableListOf<(String) -> Unit>()

    fun getAccessToken(): String? = prefs.getString("access_token", null)
    fun getRefreshToken(): String? = prefs.getString("refresh_token", null)
    fun getTokenExpiresAt(): Long = prefs.getLong("token_expires_at", 0)

    fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Long) {
        prefs.edit().apply {
            putString("access_token", accessToken)
            putString("refresh_token", refreshToken)
            putLong("token_expires_at", System.currentTimeMillis() + expiresIn * 1000)
            apply()
        }
    }

    fun clearTokens() = prefs.edit().clear().apply()

    fun isTokenExpiringSoon(): Boolean {
        val expiresAt = getTokenExpiresAt()
        if (expiresAt == 0L) return true
        return System.currentTimeMillis() >= expiresAt - 10 * 60 * 1000
    }

    fun subscribeTokenRefresh(callback: (String) -> Unit) {
        refreshSubscribers.add(callback)
    }

    fun onTokenRefreshed(token: String) {
        refreshSubscribers.forEach { it(token) }
        refreshSubscribers.clear()
    }
}

class AuthInterceptor(
    private val tokenManager: TokenManager,
    private val apiService: ApiService
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()

        if (tokenManager.isTokenExpiringSoon()) {
            synchronized(this) {
                if (tokenManager.isRefreshing) {
                    return waitForTokenRefresh(chain, request)
                } else {
                    tokenManager.isRefreshing = true
                    return refreshTokenAndRetry(chain, request)
                }
            }
        }

        tokenManager.getAccessToken()?.let {
            request = request.newBuilder()
                .header("Authorization", "Bearer $it")
                .build()
        }

        val response = chain.proceed(request)
        if (response.code == 401) {
            synchronized(this) {
                if (tokenManager.isRefreshing) {
                    return waitForTokenRefresh(chain, request)
                } else {
                    tokenManager.isRefreshing = true
                    return refreshTokenAndRetry(chain, request)
                }
            }
        }
        return response
    }

    private fun waitForTokenRefresh(chain: Interceptor.Chain, request: Request): Response {
        val latch = CountDownLatch(1)
        var newToken: String? = null
        tokenManager.subscribeTokenRefresh {
            newToken = it
            latch.countDown()
        }
        latch.await(10, TimeUnit.SECONDS)

        val newRequest = request.newBuilder()
            .header("Authorization", "Bearer ${newToken ?: ""}")
            .build()
        return chain.proceed(newRequest)
    }

    private fun refreshTokenAndRetry(chain: Interceptor.Chain, request: Request): Response {
        val refreshToken = tokenManager.getRefreshToken() ?: run {
            tokenManager.isRefreshing = false
            tokenManager.clearTokens()
            return chain.proceed(request)
        }

        return try {
            val response = apiService.refreshToken(RefreshTokenRequest(refreshToken)).execute()
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                tokenManager.saveTokens(data.token, data.refreshToken, data.expiresIn)
                tokenManager.onTokenRefreshed(data.token)
                tokenManager.isRefreshing = false

                val newRequest = request.newBuilder()
                    .header("Authorization", "Bearer ${data.token}")
                    .build()
                chain.proceed(newRequest)
            } else {
                tokenManager.isRefreshing = false
                tokenManager.clearTokens()
                chain.proceed(request)
            }
        } catch (ex: Exception) {
            tokenManager.isRefreshing = false
            throw ex
        }
    }
}
```

### 6.3 iOS（Swift + URLSession）

```swift
final class TokenManager {
    static let shared = TokenManager()
    private let userDefaults = UserDefaults.standard
    private let queue = DispatchQueue(label: "token.refresh.queue")

    private let accessTokenKey = "access_token"
    private let refreshTokenKey = "refresh_token"
    private let expiresAtKey = "token_expires_at"

    private var isRefreshing = false
    private var refreshSubscribers: [(String) -> Void] = []

    var accessToken: String? { userDefaults.string(forKey: accessTokenKey) }
    var refreshToken: String? { userDefaults.string(forKey: refreshTokenKey) }

    func save(accessToken: String, refreshToken: String, expiresIn: TimeInterval) {
        userDefaults.set(accessToken, forKey: accessTokenKey)
        userDefaults.set(refreshToken, forKey: refreshTokenKey)
        userDefaults.set(Date().timeIntervalSince1970 + expiresIn, forKey: expiresAtKey)
    }

    func clear() {
        userDefaults.removeObject(forKey: accessTokenKey)
        userDefaults.removeObject(forKey: refreshTokenKey)
        userDefaults.removeObject(forKey: expiresAtKey)
    }

    func isTokenExpiringSoon() -> Bool {
        let expiresAt = userDefaults.double(forKey: expiresAtKey)
        if expiresAt == 0 { return true }
        return Date().timeIntervalSince1970 >= expiresAt - 10 * 60
    }

    func refreshToken(completion: @escaping (Result<String, Error>) -> Void) {
        queue.sync {
            if isRefreshing {
                refreshSubscribers.append { completion(.success($0)) }
                return
            }

            guard let refreshToken = self.refreshToken else {
                completion(.failure(NSError(domain: "token", code: -1, userInfo: [NSLocalizedDescriptionKey: "Refresh Token不存在"])))
                return
            }

            isRefreshing = true
            var request = URLRequest(url: URL(string: "https://your-domain.com/api/v1/auth/refresh")!)
            request.httpMethod = "POST"
            request.httpBody = try? JSONEncoder().encode(["refreshToken": refreshToken])
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")

            URLSession.shared.dataTask(with: request) { data, response, error in
                defer { self.isRefreshing = false }
                if let error = error {
                    completion(.failure(error))
                    return
                }
                guard let data = data,
                      let resp = try? JSONDecoder().decode(ApiResponse<TokenDto>.self, from: data),
                      resp.success, let dto = resp.data else {
                    self.clear()
                    completion(.failure(NSError(domain: "token", code: -1, userInfo: [NSLocalizedDescriptionKey: "Refresh Token已过期"])))
                    return
                }
                self.save(accessToken: dto.token, refreshToken: dto.refreshToken, expiresIn: dto.expiresIn)
                let token = dto.token
                self.refreshSubscribers.forEach { $0(token) }
                self.refreshSubscribers.removeAll()
                completion(.success(token))
            }.resume()
        }
    }
}

// 使用：拦截器/网络层在请求前调用 TokenManager.shared.refreshToken，当需要时刷新
```

---

## 7. 常见问题

| 问题 | 说明 |
| --- | --- |
| Refresh Token 放在哪里？ | 移动端建议存 Keychain / EncryptedSharedPreferences；Web 建议 HttpOnly Cookie。 |
| 如何让用户“登出即失效”？ | 使用 Token 黑名单（Redis）或更新 Refresh Token 版本字段。 |
| 多端同时登录怎么办？ | 在数据库记录 Refresh Token 及设备信息，允许/限制多设备。 |
| 401 与 403 如何区分？ | 401 多半是 Token 过期/无效；403 是业务权限不足。刷新逻辑只对 401 触发。 |

---

## 8. 总结

- **服务端**：实现 Access/Refresh Token、刷新接口、可选的黑名单/审计。
- **客户端**：安全存储 Token，自动检测过期并刷新，避免并发刷新。
- **示例代码**：提供微信小程序、Android、iOS 的参考实现，可照此适配其他平台（React Native、Flutter、Web 等）。

遵循上述模式，可在保证安全性的前提下，为各类客户端提供顺畅的登录体验，减少频繁输入密码的需要。***
# Token自动刷新机制说明

## 📋 概述

Token自动刷新需要**客户端和服务器端配合**实现，两者缺一不可。

## 🔄 工作原理

### 1. 双Token机制（推荐）

**Access Token（访问令牌）**：
- 有效期短（如：15分钟-1小时）
- 用于API请求认证
- 过期后需要刷新

**Refresh Token（刷新令牌）**：
- 有效期长（如：7天-30天）
- 用于获取新的Access Token
- 存储在安全位置（HttpOnly Cookie或安全存储）

### 2. 刷新流程

```
1. 客户端检测到Access Token即将过期或已过期
   ↓
2. 客户端使用Refresh Token调用刷新接口
   ↓
3. 服务器端验证Refresh Token有效性
   ↓
4. 服务器端生成新的Access Token和Refresh Token
   ↓
5. 客户端更新本地存储的Token
   ↓
6. 客户端重试失败的请求
```

## 🖥️ 服务器端实现

### 需要实现的功能：

1. **生成Refresh Token**
   - 登录时同时返回Access Token和Refresh Token
   - Refresh Token有效期更长

2. **Token刷新接口**
   - 接收Refresh Token
   - 验证Refresh Token有效性
   - 返回新的Access Token和Refresh Token

3. **Token黑名单（可选）**
   - 登出时使Refresh Token失效
   - 防止Token被盗用后继续使用

## 📱 客户端实现

### 需要实现的功能：

1. **Token存储**
   - 安全存储Access Token和Refresh Token
   - 记录Token过期时间

2. **Token过期检测**
   - 请求前检查Token是否即将过期
   - 或捕获401错误判断Token过期

3. **自动刷新机制**
   - 拦截器/中间件自动刷新Token
   - 刷新成功后重试原请求

4. **错误处理**
   - Refresh Token也过期时，跳转登录页
   - 处理刷新失败的情况

## 📊 两种实现方案对比

| 方案 | 优点 | 缺点 | 推荐度 |
|------|------|------|--------|
| **Refresh Token** | 安全性高，可撤销Token | 实现复杂，需要存储 | ⭐⭐⭐⭐⭐ |
| **直接刷新Access Token** | 实现简单 | 安全性低，无法撤销 | ⭐⭐ |

## 🎯 推荐方案：Refresh Token

### 为什么推荐Refresh Token？

1. **安全性更高**
   - Access Token有效期短，即使泄露影响范围小
   - Refresh Token可以撤销（登出时）

2. **用户体验更好**
   - 无需频繁登录
   - 自动刷新，用户无感知

3. **符合OAuth 2.0标准**
   - 行业标准做法
   - 易于扩展和维护

## 📝 实现步骤

### 服务器端（需要实现）

1. ✅ 修改登录接口，返回Refresh Token
2. ✅ 实现Token刷新接口
3. ✅ 可选：实现Token黑名单

### 客户端（需要实现）

1. ✅ 存储Access Token和Refresh Token
2. ✅ 实现请求拦截器
3. ✅ 实现Token自动刷新逻辑
4. ✅ 处理刷新失败的情况

## 🔍 详细说明

### 服务器端职责

- **生成Token**：登录时生成Access Token和Refresh Token
- **验证Token**：验证Refresh Token的有效性
- **刷新Token**：生成新的Token对
- **撤销Token**：登出时使Token失效（可选）

### 客户端职责

- **检测过期**：检测Access Token是否过期
- **调用刷新**：调用服务器端刷新接口
- **更新Token**：更新本地存储的Token
- **重试请求**：刷新成功后重试原请求
- **处理失败**：Refresh Token也过期时跳转登录

## 💡 最佳实践

1. **Access Token有效期**：15分钟-1小时（平衡安全性和用户体验）
2. **Refresh Token有效期**：7天-30天（根据业务需求）
3. **提前刷新**：在Token过期前5-10分钟刷新（避免请求失败）
4. **单次刷新**：同一时间只允许一个刷新请求（避免并发刷新）
5. **错误处理**：Refresh Token过期时，清除本地Token，跳转登录


