# API测试指南

## 📋 概述

本文档说明如何正确测试API接口，特别是登录接口。

## 🔧 Postman配置

### 1. 登录接口测试

**接口地址**: `POST http://localhost:8086/api/v1/auth/login`

**配置步骤**:

1. **设置HTTP方法**: 选择 `POST`

2. **设置URL**: `http://localhost:8086/api/v1/auth/login`

3. **设置Headers**:
   - `Content-Type`: `application/json` ⚠️ **必须设置**
   - `Accept`: `application/json` (可选)

4. **设置Body**:
   - 选择 `raw`
   - 在右侧下拉菜单中选择 `JSON` (不是 `Text`) ⚠️ **重要**
   - 输入JSON内容：
   ```json
   {
     "username": "admin",
     "password": "bef57ec7f53a6d40beb640a780a639c83bc29ac8a9816f1fc6c5c6dcd93c4721"
   }
   ```

   **注意**:
   - 密码是SHA-256加密后的值

### 2. 常见错误

#### ❌ 错误1: Content-Type不正确

**错误信息**:
```
Content-Type 'text/plain;charset=UTF-8' is not supported
```

**原因**: Body选择了`raw`但没有设置为`JSON`格式

**解决方法**:
1. 在Body的`raw`选项右侧，将下拉菜单从`Text`改为`JSON`
2. 或者在Headers中手动添加：`Content-Type: application/json`

#### ❌ 错误2: 密码未加密

**错误信息**:
```
用户名或密码错误
```

**原因**: 密码需要SHA-256加密

**解决方法**:
- 前端使用SHA-256加密密码后再发送
- 后端会自动处理SHA-256加密的密码

## 📝 请求示例

### 1. 登录请求

**cURL示例**:
```bash
curl -X POST http://localhost:8086/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "bef57ec7f53a6d40beb640a780a639c83bc29ac8a9816f1fc6c5c6dcd93c4721"
  }'
```

**JavaScript示例**:
```javascript
fetch('http://localhost:8086/api/v1/auth/login', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
  },
  body: JSON.stringify({
    username: 'admin',
    password: 'bef57ec7f53a6d40beb640a780a639c83bc29ac8a9816f1fc6c5c6dcd93c4721'
  })
})
.then(response => response.json())
.then(data => console.log(data));
```

### 2. 刷新Token请求

**cURL示例**:
```bash
curl -X POST http://localhost:8086/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "your_refresh_token_here"
  }'
```

### 3. 调用需要认证的接口

**cURL示例**:
```bash
curl -X GET http://localhost:8086/api/v1/users/me \
  -H "Authorization: Bearer your_access_token_here"
```

## ✅ 正确配置检查清单

- [ ] HTTP方法正确（POST/GET等）
- [ ] URL完整且正确
- [ ] Headers中设置了 `Content-Type: application/json`（POST请求）
- [ ] Body选择了`raw`并设置为`JSON`格式（不是`Text`）
- [ ] JSON格式正确（字段名、括号匹配等）
- [ ] 密码已使用SHA-256加密
- [ ] 需要认证的接口已添加`Authorization: Bearer <token>`头

## 🔍 调试技巧

### 1. 查看请求详情

在Postman中：
- 点击"Code"按钮可以查看生成的cURL命令
- 检查Headers标签页确认Content-Type已设置
- 检查Body标签页确认JSON格式正确

### 2. 查看服务器日志

服务器日志会显示：
- 请求路径
- Content-Type
- 请求参数
- 错误信息

### 3. 使用Swagger UI测试

访问 `http://localhost:8086/swagger-ui.html`：
- 可以直接在浏览器中测试API
- 自动处理Content-Type
- 自动生成请求示例

## 📚 相关文档

- [移动端支持说明](MOBILE_SUPPORT_GUIDE.md)
- [Token刷新机制说明](TOKEN_REFRESH_GUIDE.md)

