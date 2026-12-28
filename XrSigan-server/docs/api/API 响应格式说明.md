# API 响应格式说明

本文档描述当前统一的 API 响应规范，方便前后端在日常开发中对齐约定。

---

## 1. 统一响应模型

所有接口返回 `ApiResponse<T>`：

```json
{
  "success": true,
  "message": "操作成功",
  "data": {},
  "errorCode": null
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `success` | `boolean` | 业务是否成功 |
| `message` | `string` | 友好提示，失败时包含原因 |
| `data` | `T / null` | 实际业务数据，可为对象、数组或标量 |
| `errorCode` | `string / null` | 预留的错误编码，方便前端/第三方识别异常类型 |

### 常见示例

- **无数据的成功**
  ```json
  {"success": true, "message": "删除成功", "data": null}
  ```
- **带布尔结果的检查接口**
  ```json
  {"success": true, "message": "检查完成", "data": false}
  ```
- **失败响应**
  ```json
  {"success": false, "message": "删除失败：该角色在使用中", "errorCode": "ROLE_IN_USE"}
  ```

---

## 2. 控制器规范

1. **Controller 返回值**：统一返回 `ApiResponse<T>` 或 `ApiResponse.success()/error()` 工具方法的结果，避免手工拼 JSON。
2. **异常处理**：在 `GlobalExceptionHandler` 中已统一封装异常 → `ApiResponse`，业务内直接抛出 `BizException` 即可。
3. **分页数据**：`data` 中通常放 `{ "records": [], "total": 0 }` 或直接返回 DTO 列表，保持结构清晰。
4. **检查类接口**：建议返回布尔、数字或对象，放在 `data` 字段中，前端始终读取 `data`。

---

## 3. 前端调用约定

- 统一使用 `response.json()` 解析结果。
- 判断逻辑示例：
  ```javascript
  fetch('/console/users', { method: 'POST', body: formData })
    .then(res => res.json())
    .then(resp => {
      if (resp.success) {
        showMessage(resp.message || '保存成功', 'success');
      } else {
        showMessage(resp.message || '保存失败', 'error');
      }
    });
  ```
- 对于检查类接口使用 `resp.data` 作为最终值，例如：
  ```javascript
  if (resp.success && resp.data) {
    // 已存在
  }
  ```

---

## 4. 与历史接口的兼容性

所有旧接口已完成迁移；如需接入遗留系统，可依据以下策略：

1. 在新接口外再包一层适配器（例如 `/legacy/**`），在 Controller 内转换为旧格式。
2. 若确需返回原始字符串，可直接返回 `ResponseEntity<String>`，但需在文档中标明“不走统一响应”。

---

## 5. 常见问题

| 问题 | 处理建议 |
| --- | --- |
| 需要返回分页数据 | `data` 建议使用 `{ "records": [...], "total": 100 }` |
| 错误需要区分类型 | 设置 `errorCode`，前端按 code 做差异化提示 |
| 第三方系统只接受 HTTP 状态码 | 可以在 `success=false` 的同时返回 `4xx/5xx` HTTP 状态码 |

---

## 6. 快速检查清单

- Controller 是否全部返回 `ApiResponse<T>`？
- 前端是否统一读取 `success/message/data`？
- 是否为检查接口提供了布尔/枚举结果并放在 `data` 中？
- 是否在异常处理里补充了 `errorCode`（如有需要）？

---

统一响应规范便于前后端协作和日志排查，请在新增接口或对接外部团队时引用本说明文档。若有新的字段需求，可在 `ApiResponse` 类中集中扩展，避免出现多套格式。

