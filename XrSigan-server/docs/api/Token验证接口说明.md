# Token验证接口说明

## 📋 接口信息

**接口地址**: `GET /api/v1/auth/validate`

**功能**: 验证当前Token是否有效

**认证**: 需要携带有效的JWT Token

## 🎯 用途说明

### 核心作用

`/api/v1/auth/validate` 接口用于**客户端主动验证Token是否有效**。

### 工作原理

1. **客户端发送请求**：携带Token到验证接口
2. **服务器验证**：`JwtAuthenticationFilter` 自动验证Token
3. **返回结果**：如果请求能到达Controller，说明Token有效

```java
@GetMapping("/validate")
public ResponseEntity<ApiResponse<Boolean>> validateToken() {
    // 如果能够到达这里，说明Token有效（由JwtAuthenticationFilter验证）
    return ResponseEntity.ok(ApiResponse.success("Token有效", true));
}
```

**注意**：如果Token无效，请求会在 `JwtAuthenticationFilter` 中被拦截，不会到达Controller。

## 📱 使用场景

### 1. 应用启动时检查Token

**场景**：用户重新打开应用，检查本地存储的Token是否仍然有效

```javascript
// 微信小程序示例
function checkTokenOnAppLaunch() {
  const token = wx.getStorageSync('token');
  if (!token) {
    // 没有Token，跳转登录
    wx.redirectTo({ url: '/pages/login/login' });
    return;
  }
  
  // 验证Token是否有效
  wx.request({
    url: 'https://your-domain.com/api/v1/auth/validate',
    method: 'GET',
    header: {
      'Authorization': 'Bearer ' + token
    },
    success: (res) => {
      if (res.data.success) {
        // Token有效，继续使用
        console.log('Token有效，用户已登录');
      } else {
        // Token无效，跳转登录
        wx.redirectTo({ url: '/pages/login/login' });
      }
    },
    fail: () => {
      // 请求失败，可能是Token无效，跳转登录
      wx.redirectTo({ url: '/pages/login/login' });
    }
  });
}
```

### 2. 定期检查Token状态

**场景**：应用运行过程中，定期检查Token是否即将过期

```javascript
// 每5分钟检查一次Token
setInterval(() => {
  validateToken();
}, 5 * 60 * 1000);

function validateToken() {
  const token = wx.getStorageSync('token');
  if (!token) return;
  
  wx.request({
    url: 'https://your-domain.com/api/v1/auth/validate',
    method: 'GET',
    header: {
      'Authorization': 'Bearer ' + token
    },
    success: (res) => {
      if (!res.data.success) {
        // Token已失效，尝试刷新或跳转登录
        refreshTokenOrLogin();
      }
    }
  });
}
```

### 3. 页面切换时验证

**场景**：进入需要登录的页面时，先验证Token

```javascript
// 页面onLoad时
onLoad() {
  this.validateTokenBeforeEnter();
}

validateTokenBeforeEnter() {
  const token = wx.getStorageSync('token');
  if (!token) {
    wx.redirectTo({ url: '/pages/login/login' });
    return;
  }
  
  wx.request({
    url: 'https://your-domain.com/api/v1/auth/validate',
    method: 'GET',
    header: {
      'Authorization': 'Bearer ' + token
    },
    success: (res) => {
      if (res.data.success) {
        // Token有效，加载页面数据
        this.loadData();
      } else {
        // Token无效，跳转登录
        wx.redirectTo({ url: '/pages/login/login' });
      }
    }
  });
}
```

### 4. 判断是否需要重新登录

**场景**：在调用业务API前，先验证Token，避免401错误

```javascript
// 在调用业务API前验证
async function callBusinessAPI() {
  // 先验证Token
  const isValid = await validateToken();
  if (!isValid) {
    // Token无效，跳转登录
    return;
  }
  
  // Token有效，调用业务API
  wx.request({
    url: 'https://your-domain.com/api/v1/users/me',
    method: 'GET',
    header: {
      'Authorization': 'Bearer ' + wx.getStorageSync('token')
    },
    success: (res) => {
      console.log(res.data);
    }
  });
}

function validateToken() {
  return new Promise((resolve) => {
    wx.request({
      url: 'https://your-domain.com/api/v1/auth/validate',
      method: 'GET',
      header: {
        'Authorization': 'Bearer ' + wx.getStorageSync('token')
      },
      success: (res) => {
        resolve(res.data.success);
      },
      fail: () => {
        resolve(false);
      }
    });
  });
}
```

## ⚠️ 注意事项

### 1. 不是必须的

**重要**：这个接口**不是必须调用的**！

- 客户端可以直接调用业务API
- 如果Token无效，业务API会返回401错误
- 客户端捕获401错误后处理即可

### 2. 性能考虑

- 每次验证都需要一次HTTP请求
- 如果频繁调用，会增加服务器压力
- **建议**：只在必要时调用（如应用启动时）

### 3. 替代方案

**更好的做法**：
- 在客户端解析Token，检查过期时间（不需要请求服务器）
- 只在Token即将过期时调用刷新接口
- 业务API返回401时再处理

```javascript
// 客户端解析Token（不需要请求服务器）
function isTokenExpired(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    const exp = payload.exp * 1000; // 转换为毫秒
    return Date.now() >= exp;
  } catch (e) {
    return true;
  }
}

// 使用示例
if (isTokenExpired(token)) {
  // Token已过期，刷新或重新登录
  refreshTokenOrLogin();
} else {
  // Token有效，直接使用
  callBusinessAPI();
}
```

## 🔄 与其他接口的关系

### 接口对比

| 接口 | 用途 | 何时调用 |
|------|------|---------|
| `POST /api/v1/auth/login` | 登录获取Token | 用户登录时 |
| `POST /api/v1/auth/refresh` | 刷新Token | Token即将过期时 |
| `GET /api/v1/auth/validate` | 验证Token | 需要主动检查Token时（可选） |
| `GET /api/v1/users/me` | 获取用户信息 | 需要用户信息时（会自动验证Token） |

### 推荐流程

```
应用启动
  ↓
检查本地Token是否存在
  ↓
如果存在，解析Token检查过期时间（客户端）
  ↓
如果即将过期，调用刷新接口
  ↓
如果已过期，跳转登录
  ↓
如果有效，直接使用（不需要调用validate接口）
```

## 💡 最佳实践

### 推荐做法

1. **应用启动时**：
   - 检查本地Token是否存在
   - 如果存在，解析Token检查过期时间（客户端）
   - 如果过期，跳转登录
   - 如果即将过期，调用刷新接口

2. **业务API调用时**：
   - 直接调用业务API
   - 如果返回401，说明Token无效
   - 捕获401错误，刷新Token或跳转登录

3. **不需要频繁调用validate接口**：
   - 客户端可以自己解析Token检查过期
   - 业务API会自动验证Token
   - validate接口主要用于特殊场景

### 不推荐做法

❌ 每次调用业务API前都调用validate接口
- 增加不必要的请求
- 影响性能

❌ 定期调用validate接口
- 浪费资源
- 客户端可以自己检查过期时间

## ✅ 总结

### `/api/v1/auth/validate` 的作用

1. **主动验证Token有效性**
2. **判断是否需要重新登录**
3. **应用启动时检查登录状态**

### 使用建议

- ✅ **推荐使用场景**：应用启动时检查Token
- ⚠️ **可选使用场景**：页面切换时验证
- ❌ **不推荐**：频繁调用或定期调用

### 替代方案

- 客户端解析Token检查过期时间（不需要请求服务器）
- 业务API返回401时处理（自动验证）

**结论**：这个接口是**可选的**，主要用于客户端主动检查Token状态。大多数情况下，客户端可以自己解析Token检查过期，或者直接调用业务API（会自动验证Token）。

