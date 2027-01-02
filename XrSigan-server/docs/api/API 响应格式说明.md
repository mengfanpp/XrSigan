# API 响应格式说明

`/api/v1/**` 的 JSON 接口统一返回 `ApiResponse<T>`：

```json
{
  "success": true,
  "message": "操作成功",
  "data": {},
  "errorCode": null
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `success` | `boolean` | 业务是否成功 |
| `message` | `string` | 提示文案 |
| `data` | 任意 / `null` | 业务数据 |
| `errorCode` | `string` / `null` | 可选错误码，例如 `PasswordExpired`、`SessionKicked` |

登录失败、业务校验失败也经常仍返回 HTTP 200，由 `success=false` 表示。未登录为 401，无权限或密码过期为 403。

## 分页

管理端列表的 `data` 使用 Spring `Page` 结构，前端读 `content` 和 `totalElements`：

```json
{
  "content": [],
  "totalElements": 0,
  "totalPages": 0,
  "number": 0,
  "size": 10
}
```

待办列表同样把条目放在 `content`，并带 `totalElements`。

## 未捕获异常

Controller 里直接返回的失败走 `ApiResponse`。未捕获异常由 `GlobalExceptionHandler` 处理。`/api/**` 上的部分异常会返回：

```json
{
  "code": 404,
  "type": "NOT_FOUND",
  "message": "资源不存在"
}
```

这不是 `ApiResponse`。管理端和小程序请求会带 `X-Requested-With: XMLHttpRequest`，以便拿到 JSON 而不是门户错误页。详见 [异常处理说明](../development/异常处理说明.md)。

文件下载、AI 的 SSE 流、CMS 的 `/sitemap.xml` 不走这套 JSON。
