# AI 助手：RAG、Tool 与 Agent

AI 助手默认关闭（`app.ai.enabled: false`）。启用后还需配置 OpenAI 兼容接口的模型和 Key，见 [SPRING_AI_SETTINGS.md](SPRING_AI_SETTINGS.md)。

## 三句话

| 能力 | 含义 | 本仓库里对应什么 |
|------|------|------------------|
| **RAG = 文档记忆** | 把已入库文档切块检索，回答「产品是什么、怎么配、文档怎么写」 | 知识库 + `RetrievalAugmentationAdvisor` |
| **Tool = 实时查询** | 查当前运行事实。当前实现是只读查询 | `countUsers` / `getSystemConfig` / `getAiKnowledgeStatus` |
| **Agent = 多步编排 + 观察** | 按身份决定能用哪些能力，需要时连续调用 Tool，并把过程推到页面上 | Agent Profile + Tool 循环 + SSE `tool` 事件 |

对话仍然走同一条 Chat 链路。Agent 是编排方式：普通助手主要用文档记忆；运维只读 Agent 在文档记忆之外再编排只读 Tool，并让用户看见它正在干活。

## 怎么配合

```text
用户提问
  │
  ├─ 上下文：token 滑窗 + 较早摘要 + Tool/引用摘要回灌
  │
  ├─ RAG：跟进提问先改写检索句 → 检索知识库片段 → 注入上下文（文档记忆）
  │
  ├─ Agent Profile
  │     普通助手        → 只依据文档回答
  │     运维只读 Agent  → 需要实时事实时调用 Tool
  │
  └─ SSE 观察
        start → tool（可选）→ sources（可选）→ delta → done
```

| 问题类型 | 走哪条能力 | 示例 |
|----------|------------|------|
| 产品、模块、配置说明 | RAG | 「XrSigan 有哪些模块？」 |
| 表、字段、关联 | RAG（SCHEMA 数据字典） | 「users 表有哪些字段？」 |
| 此刻的数量、开关、索引状态 | Tool | 「现在系统有多少用户？」 |
| 先查再判断的运维问题 | Agent 多步编排 | 「知识库现在要不要重建索引？」 |

知识库回答「文档里写了什么」。Tool 回答「系统现在是什么状态」。需要两者一起判断时，由运维只读 Agent 分步完成。

## Agent Profile

| Profile | 页面文案 | 能力 |
|---------|----------|------|
| `assistant`（默认） | 普通助手 | RAG 文档问答；实时数量/状态请用户切换身份 |
| `ops-readonly` | 运维只读 Agent | RAG + 只读 Tool（配置页 `toolsEnabled=true` 时） |

- 新对话默认跟配置页的「默认 Agent Profile」
- 会话会记住当时选用的 Profile（`ai_chat_conversations.agent_profile`）
- `toolsEnabled=false` 或模型不支持 Tool 时，运维身份仍可对话，只是无法查询实时数据

## 观察：对话页能看到什么

流式接口 `POST /api/v1/admin/ai/chat/stream`：

1. `start`：会话 id（Profile 随请求与会话落库）
2. `tool`：只读工具 `start` / `end` / `error`（运维 Agent 调用时）
3. `sources`：RAG 引用文档
4. `delta`：回答增量
5. `done` / `error`

页面据此显示「正在查询知识库状态」「已完成：查询系统配置」等进度，用户能看见 Agent 的中间步骤。轨迹会写入该轮助手消息，重开会话仍可回看。每次 Tool 调用写入操作日志。单次提问受 `app.ai.tools.max-rounds` / `timeout-ms` 限制。

## 演示场景：知识库要不要重建

选「运维只读 Agent」，可用建议按钮「知识库要不要重建？」，或直接问：

> 知识库现在要不要重建索引？请先查状态和配置再给建议。

预期多步：

1. `getAiKnowledgeStatus`：篇数/块数、是否正在重建、`rebuildSignals`
2. `getSystemConfig`，`configKey=ai.provider`：当前 Embedding / 对话模型等脱敏摘要
3. 给出「建议重建 / 暂不必重建 / 正在重建请等待」，并写清依据

Agent 只给建议。真正重建仍由人在对话页点「重建知识库索引」，或到知识库页重建当前库 / 全部。  
`ai.provider` 不回传 API Key。

## 只读 Tool

仅「运维只读 Agent」挂载。普通助手不注册 Tool。

| Tool | 说明 |
|------|------|
| `countUsers` | 用户总数 / 启用 / 禁用 / 已删除 |
| `getSystemConfig` | 按 key 读配置摘要；`ai.provider` 只返回脱敏字段 |
| `getAiKnowledgeStatus` | RAG 索引状态、上传文件数、重建信号 |

限制：`app.ai.tools.max-rounds` 默认 8，`timeout-ms` 默认 15000。Tool 只读，不改配置、不改用户。每次调用写入操作日志。`ai.provider` 不回传 API Key。

## 当前边界

- 使用 Spring AI 的 ChatClient、Tool 循环和 RAG Advisor
- 写配置、改用户、执行重建，仍走管理端原有按钮和权限
- 入口权限是已登录 + `ai.chat`
- 多轮对话会按 token 裁剪近期窗口，并把更早内容压成会话摘要

## 相关文档

| 文档 | 内容 |
|------|------|
| [SPRING_AI_KNOWLEDGE.md](./SPRING_AI_KNOWLEDGE.md) | 分库、上传、标签、重建 |
| [SPRING_AI_SETTINGS.md](./SPRING_AI_SETTINGS.md) | 供应商、默认 Profile、启用 Tool |
