# API 测试指南

本地源码默认 `http://localhost:8088`。Docker Compose 对外端口默认 `8080`。开发环境也可用 Swagger UI：`http://localhost:8088/swagger-ui.html`。

登录提交明文密码。会话说明见 [登录会话说明](登录会话说明.md)。

## 登录

```bash
curl -c cookies.txt -X POST http://localhost:8088/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"aaaaaa"}'
```

后台打开验证码时，先 `GET /api/v1/auth/captcha`，再在登录 body 里带上 `captchaId` 和 `captcha`。

登录成功后，响应体里有 `token` 和 `refreshToken`，同时 `Set-Cookie` 写入 `xrsigan_access`、`xrsigan_refresh`。

## 带会话调用

Cookie：

```bash
curl -b cookies.txt http://localhost:8088/api/v1/users/me
```

或 Bearer：

```bash
curl -X GET http://localhost:8088/api/v1/users/me \
  -H "Authorization: Bearer <access_token>"
```

## 刷新

管理端和小程序靠 Cookie 刷新：

```bash
curl -b cookies.txt -c cookies.txt -X POST http://localhost:8088/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{}'
```

其他客户端可以提交 `{ "refreshToken": "..." }`。

## 常见错误

- `Content-Type` 不是 `application/json`：登录接口会拒绝。
- 提交了旧的 SHA-256 哈希：会提示用户名或密码错误。
- 验证码开启却没提交：登录失败。
