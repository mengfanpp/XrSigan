# CSRF 说明

管理端和 H5 的登录态在 HttpOnly Cookie 里。跨站页面如果能让浏览器自动带上这些 Cookie 发写请求，就构成 CSRF。

当前 `/api/**` 的安全链关闭了 Spring Security 的 CSRF Token。实际约束是：

- Cookie 为 `SameSite=Lax`：跨站的 POST 等写请求默认不会带上 Cookie。同站跳转的顶层 GET 仍会带上。
- CORS 只允许配置的来源，并允许携带凭证。开发默认是 localhost，生产应改成具体域名。
- 写接口使用 JSON。跨站 HTML 表单发不出 `Content-Type: application/json` 的请求。

因此，当前防护依赖 SameSite、CORS 和 JSON，而不是 CSRF Token。若以后要支持跨站前端，或把 Cookie 改成 `SameSite=None`，需要重新评估并补上 CSRF Token 或其他等价措施。

门户页面是服务端渲染的公开页，不使用这套登录 Cookie 做管理写操作。
