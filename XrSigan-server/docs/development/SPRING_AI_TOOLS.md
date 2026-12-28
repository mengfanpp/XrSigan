# AI Tool Calling（只读业务查询）

> 分支：`feature/spring-ai-spike`  
> RAG = 文档记忆；Tool = 实时查询。二者如何被 Agent 编排，见 [SPRING_AI_AGENT.md](SPRING_AI_AGENT.md)

## 目标

助手在需要时调用只读工具获取事实，避免幻觉：

| Tool | 说明 |
|------|------|
| `countUsers` | 用户总数 / 启用 / 禁用 / 已删除 |
| `getSystemConfig` | 按 key 读配置摘要；`ai.provider` 只返回模型名等脱敏字段 |
| `getAiKnowledgeStatus` | RAG 索引状态、上传文件数、重建信号 |

## 挂载方式

`AiAdminTools`（`@Tool` 方法）→ 包装为可观察回调 → `ChatClient.Builder.defaultToolCallbacks(...)`  
仅「运维只读 Agent」在 `AiRuntimeHolder.apply` 时挂上（与 RAG Advisor 共存）。「普通助手」不注册 Tool。

流式对话会推 SSE `tool` 事件（`start` / `end` / `error`），对话页据此显示 Agent 正在调用哪个只读工具。本轮轨迹写入助手消息 `tools_json`，重开会话可回看。

每次 Tool 结束（成功 / 失败 / 超时 / 超轮次）会写一条操作日志：`operation=AI调用工具：…`，`resourceType=ai`，`resourceId=会话 id`。

限制（`app.ai.tools`）：

- `max-rounds`：单次提问最多执行次数，默认 8；超出后不再真正调用，返回错误给模型
- `timeout-ms`：单次 Tool 超时，默认 15000

已有库升级：`docs/db/mysql/alter_ai_chat_add_tools_json.sql`、`docs/db/postgresql/alter_ai_chat_add_tools_json.sql`。开发环境 `ddl-auto=update` 会自动加列。

## 安全

- 仅只读；不提供写配置 / 改用户  
- `ai.provider` 只回模型名等脱敏摘要，不含 API Key；其它含 password/secret/api-key/token 的 key 不回说明文  
- 依赖管理端已鉴权的 `ai.chat` 对话入口  
- Tool 调用写入操作日志，参数与结果只保留脱敏摘要  

## 验证

1. 对话页选「运维只读 Agent」后问「现在系统有多少用户？」→ 应返回真实 count，并看到「正在查询用户数量」
2. 「知识库上次索引了多少篇？」→ 调 `getAiKnowledgeStatus`，页面显示对应 Tool 进度
3. 「知识库现在要不要重建索引？」→ 应依次调用 `getAiKnowledgeStatus`、`getSystemConfig(ai.provider)`，再给出是否重建建议
4. 「XrSigan 有哪些模块？」→ 仍主要靠 RAG，不必强行调 tool  
5. 询问 API Key → 应拒绝或说明不能展示明文；`ai.provider` 不回 Key  

## 相关代码

| 路径 | 说明 |
|------|------|
| `ai/service/AiAdminTools.java` | Tool 实现 |
| `ai/service/AiObservingToolCallback.java` | Tool 执行前后发进度事件 |
| `ai/service/AiToolCallSession.java` | 轨迹汇总、轮次上限、超时 |
| `ai/service/AiToolAuditService.java` | Tool 调用写入操作日志 |
| `ai/service/AiRuntimeHolder.java` | 挂载 tools + system prompt |
| `ai/service/AiOpenAiClientFactory.java` | `createChatClient(..., tools)` |
| `controller/api/admin/AdminAiChatController.java` | SSE `tool` 事件；消息回放 `tools` |
| [SPRING_AI_AGENT.md](SPRING_AI_AGENT.md) | RAG / Tool / Agent 分工 |
