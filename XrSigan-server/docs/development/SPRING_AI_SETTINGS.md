# AI 助手运行时配置（管理端）

> 分支：`feature/spring-ai-spike`  
> 策略：**方案 2** — 保存后提示「需重建索引 / 短暂不可用」，并提供「测试连接」  
> 入口：AI 助手菜单下的「配置」，**不进**系统管理 / 系统设置

## 1. 目标

在管理端改 `api-key` / `base-url` / 对话模型 / Embedding 模型后：

1. **无需重启**即可对后续对话生效（运行时刷新 Chat / Embedding 客户端）
2. 明确告知：改 Embedding 相关项后向量索引可能失效，需重建；重建期间短暂不可用
3. 保存前可用「测试连接」验证 key / 模型是否可用

冷启动仍可用 `application.yml` / 环境变量作默认；库内有配置时 **DB 覆盖 YAML**。

## 2. 范围

| 做 | 不做 |
|----|------|
| `baseUrl`、`apiKey`、`chatModel`、`embeddingModel`、`toolsEnabled`、`defaultAgentProfile` | 塞进「系统设置」大页 |
| GET/PUT 配置 API + 测试连接 API | 多租户、密钥加密机 |
| 运行时重建 `ChatClient` / `EmbeddingModel` / `VectorStore` 引用 | 改 RAG topK 等到本页（仍走 yml） |
| AI 菜单：对话 + 配置 | 上传知识库 UI |

## 3. 存储

`system_configs` 一条 JSON，key：`ai.provider`

```json
{
  "baseUrl": "https://dashscope.aliyuncs.com/compatible-mode/v1",
  "apiKey": "...",
  "chatModel": "qwen-plus",
  "embeddingModel": "text-embedding-v3",
  "toolsEnabled": true,
  "defaultAgentProfile": "assistant"
}
```

- 读接口：**脱敏** `apiKeyMasked`（如 `sk-****abcd`），不回传明文
- 写接口：`apiKey` 空字符串 = **保留原值**；有值则覆盖
- 无 DB 记录时：`source=yaml`，表单回填当前 Environment / `spring.ai.openai.*`

## 4. API（权限复用 `ai.chat`）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/admin/ai/settings` | 表单数据 + `source` |
| PUT | `/api/v1/admin/ai/settings` | 落库 → 运行时刷新 → 返回是否 `needsReindex` |
| POST | `/api/v1/admin/ai/settings/test` | 用表单（或当前生效）配置试调一次 chat + embedding，不落库 |

保存响应示例字段：

- `needsReindex`：embedding 模型变更，或 baseUrl/apiKey 变更（检索仍依赖 embedding 客户端）
- `message`：中文提示「配置已生效；知识库建议重建索引，重建期间短暂不可用」

## 5. 运行时刷新

Spring AI OpenAI 自动配置的 `ChatModel` / `EmbeddingModel` **启动时钉死**，不能改 yml 热生效。本方案：

```text
YAML / env 默认  ──┐
                   ├─→ AiProviderSettings（effective）
system_configs ────┘
                         │
                         ▼
              OpenAiSetup.setupSyncClient
                         │
         ┌───────────────┼───────────────┐
         ▼               ▼               ▼
   OpenAiChatModel  EmbeddingModel  (可选同一 client)
         │               │
         ▼               ▼
     ChatClient     SimpleVectorStore + RAG Advisor
         │               │
         └──── AiRuntimeHolder（AtomicReference）────┘
```

- 对话 / SSE：从 Holder 取 `ChatClient`（不再假定 Bean 永不换）
- 知识库索引 / 检索：从 Holder 取 `EmbeddingModel` + `VectorStore`
- **保存后**：重建 client → 新 `VectorStore`；若 `needsReindex=false` 则尝试 `load` 原 store 文件；若 embedding 模型名变了则不加载旧文件并标记需重建
- 重建索引期间：沿用现有 `AiKnowledgeIndexer` 互斥；UI 提示短暂不可用

## 6. 前端

- 菜单：`AI 助手` 改为分组 — **对话**（`/ai`）、**配置**（`/ai/settings`）
- 配置页字段：Base URL、API Key（密码框）、对话模型、Embedding 模型、默认 Agent Profile、启用 Tool
- 对话页可选「普通助手 / 运维只读 Agent」；会话会记住所用 Profile
- 按钮：**测试连接**、**保存**；保存成功若 `needsReindex` → `dialog` 提示并可跳转对话页点「重建知识库索引」或本页提供二次入口

## 7. 权限与安全

- URL 映射：`/ai/settings`、`/ai/settings/test` → `ai.chat`（与对话同权，避免再开一权限种子）
- API Key 仅存 `system_configs`，日志禁止打印明文；接口脱敏
- 不把默认 key 写进仓库 yml（继续 `${OPENAI_API_KEY:}`）

## 8. 验证清单

1. 仅 YAML key：配置页 `source=yaml`，测试连接成功  
2. 保存新 key/模型：对话立即用新配置；响应含 `needsReindex`  
3. 改 embedding 模型后不重建：检索质量差或失败 → 重建后恢复  
4. 测试连接填错 key：明确失败，不落库  
5. 菜单在 AI 下，系统管理里无此项  

## 相关代码（实现后）

| 路径 | 说明 |
|------|------|
| `ai/config/AiProviderConfigKeys.java` | config key |
| `ai/service/AiProviderSettingsService.java` | buildForm / saveForm / test |
| `ai/service/AiRuntimeHolder.java` | 运行时 Chat/Embedding/Store |
| `ai/service/AiOpenAiClientFactory.java` | OpenAiSetup 组装 |
| `ai/service/AiRuntimeBootstrap.java` | 启动初始化 Holder |
| `controller/.../AdminAiSettingsController.java` | REST |
| `XrSigan-console/src/views/ai/AiSettingsView.vue` | 配置页 |
| `docs/development/SPRING_AI_SPIKE.md` | Chat 总览（可互链） |
| `docs/development/SPRING_AI_AGENT.md` | RAG / Tool / Agent 分工 |
