# AI 助手运行时配置

入口：管理端「AI 助手 → 配置」。不放在系统设置里。

在管理端改 API Key、Base URL、对话模型或 Embedding 模型后：

1. **无需重启**即可对后续对话生效（运行时刷新 Chat / Embedding 客户端）
2. 明确告知：改 Embedding 相关项后向量索引可能失效，需重建；重建期间短暂不可用
3. 保存前可用「测试连接」验证 key / 模型是否可用

冷启动仍可用 `application.yml` / 环境变量作默认；库内有配置时 **DB 覆盖 YAML**。

配置项：`baseUrl`、`apiKey`、`chatModel`、`embeddingModel`、`toolsEnabled`、`defaultAgentProfile`。RAG 的 topK 等仍走 YAML。

## 存储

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

## API（权限 `ai.chat`）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/admin/ai/settings` | 表单数据 + `source` |
| PUT | `/api/v1/admin/ai/settings` | 落库 → 运行时刷新 → 返回是否 `needsReindex` |
| POST | `/api/v1/admin/ai/settings/test` | 用表单（或当前生效）配置试调一次 chat + embedding，不落库 |

保存响应示例字段：

- `needsReindex`：embedding 模型变更，或 baseUrl/apiKey 变更（检索仍依赖 embedding 客户端）
- `message`：中文提示「配置已生效；知识库建议重建索引，重建期间短暂不可用」

## 运行时刷新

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

## 前端

- 菜单：AI 助手下的对话 `/ai`、配置 `/ai/settings`、知识库
- 配置页可测试连接并保存。若 `needsReindex`，提示重建知识库索引
- 对话页可选普通助手或运维只读 Agent

## 权限与安全

- `/api/v1/admin/ai/settings` 使用 `ai.chat`
- API Key 存在 `system_configs`，读接口只返回脱敏值
- 仓库配置只用 `${OPENAI_API_KEY:}`，不写默认 Key

相关说明见 [SPRING_AI_AGENT.md](SPRING_AI_AGENT.md)。
