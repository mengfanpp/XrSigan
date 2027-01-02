# MCP 接入计划

> 更新日期：2026-12-29  
> 状态：计划已定，尚未改代码。  
> 配套文档：[SPRING_AI_AGENT.md](SPRING_AI_AGENT.md)、[SPRING_AI_SETTINGS.md](SPRING_AI_SETTINGS.md)

当前仓库没有 MCP 实现。管理端 AI 助手已有内部只读 Tool：`countUsers`、`getSystemConfig`、`getAiKnowledgeStatus`，由 `AiAdminTools` 提供，并挂到 `ChatClient`。MCP 是把工具的发现和调用接到标准协议上，不另起一套聊天或 Agent 框架。

改动放在产品仓 `XrSigan`。`XrSigan-core` 不改。

---

## 0. 已锁定决策

| 项 | 决定 |
|----|------|
| 第一期 | 只读 MCP Server。外部客户端连接 XrSigan，调用只读工具 |
| 第二期 | MCP Client。管理端助手调用外部 MCP 服务 |
| 依赖 | Spring AI `2.1.1`，与现有 `spring-ai.version` 一致 |
| 传输 | Streamable HTTP。显式设置协议，不使用已弃用的 SSE |
| 默认开关 | MCP 默认关闭。未开启时现有启动和对话行为不变 |
| Server 端点 | `/api/v1/admin/ai/mcp` |
| Server 权限 | 新增 `ai.mcp`，只授予管理员 |
| Client 权限 | 新增 `ai.mcp.manage`，与普通用户的 `ai.chat` 分开 |
| 首期不做 | 写操作、STDIO、OAuth、可视化流程编排、MCP Resources / Prompts |

Spring AI `2.1.1` 的 BOM 已包含：

- `spring-ai-starter-mcp-server-webmvc`
- `spring-ai-starter-mcp-client`

`XrSigan-server` 使用 WebMVC，Server 用 webmvc starter。不在正在运行的 Web 进程里使用 STDIO，避免标准输出和日志互相占用。

---

## 1. 目标与完成定义

第一期完成后：

1. 未开启 MCP 时，服务行为与现在一致。
2. 开启后，MCP Inspector 和至少一个常用客户端能列出并调用只读工具。
3. 匿名请求返回 401，没有 `ai.mcp` 权限返回 403。
4. 配置查询不返回 API Key 或其他敏感值。
5. 每次工具调用写入操作日志。
6. Docker Compose 的 `8080` 入口可以连通该端点。

第二期完成后：

1. 管理员可新增外部 MCP 连接，测试通过后无需重启即可在对话中使用。
2. 未勾选的外部工具不会进入模型可用工具列表。
3. 外部服务不可用时，助手仍能对话并给出提示。
4. 外部工具调用同样有进度、轨迹和审计。
5. 接口和日志中看不到外部服务凭据。

---

## 2. 现状约束

实施时按这些现有行为设计，避免 MCP 变成旁路：

| 现状 | 对 MCP 的影响 |
|------|----------------|
| `app.ai.enabled` 默认 `false`，`spring.ai.model.chat` 默认 `none` | MCP 也必须默认关闭 |
| `/api/**` 走 JWT；`/api/v1/admin/**` 由 `PermissionFilter` 做权限检查 | Server 端点放在该前缀下，复用认证和权限 |
| 非 `/api/**` 路径默认拒绝 | 不把 MCP 端点放在 `/mcp`，避免改 Web 安全链的默认拒绝 |
| Nginx 已代理 `/api/`，关闭缓冲，读超时 600 秒 | Compose 入口可直接复用 |
| `ChatClient` 由 `AiRuntimeHolder` 运行时重建，不在启动时钉死 | Client 连接也要运行时管理，不能只靠启动期 YAML |
| 内部 Tool 只挂在「运维只读 Agent」 | 外部工具不挂到这个身份上，因为外部服务可能带写操作 |
| `AiObservingToolCallback` 在没有 `AiToolCallSession` 时直接调用原工具 | MCP Server 调用没有对话会话，必须单独做审计、超时和限流 |
| JWT 默认约 24 小时过期，单设备登录可能踢下线 | 外部客户端长期使用需要可撤销的 MCP 访问令牌 |
| 现有代码没有 API Key 认证实现 | 访问令牌需要新做 |
| `AiToolEventSupport` 只认识三个内置工具名 | 外部工具需要通用脱敏，避免把返回内容原样写入日志 |

---

## 3. 第一期：只读 MCP Server

预计 3–4 天。完成后可以单独发布。

### 3.1 依赖与开关

- [ ] `XrSigan-server/pom.xml` 增加 `spring-ai-starter-mcp-server-webmvc`，版本使用 `${spring-ai.version}`。
- [ ] `application-common.yml` 将 `spring.ai.mcp.server.enabled` 默认设为 `false`。
- [ ] 新增 `app.ai.mcp.server.enabled`，默认 `false`。仅当它和 `app.ai.enabled` 同时为 `true` 时启用。
- [ ] 显式设置 `spring.ai.mcp.server.protocol=STREAMABLE`。
- [ ] 端点路径设为 `/api/v1/admin/ai/mcp`。

### 3.2 权限

- [ ] `AiPermissionDefinitions` 增加权限 `ai.mcp`。
- [ ] 将该端点的 GET、POST、DELETE 显式映射到 `ai.mcp`，避免被推断成其他动作。
- [ ] 初始化数据只把 `ai.mcp` 授给管理员角色。
- [ ] 每个工具再校验对应业务权限。例如 `getSystemConfig` 还要求系统配置的查看权限。

### 3.3 工具

把 `AiAdminTools` 的查询和脱敏逻辑抽成共享只读服务，内部对话和 MCP 共用同一实现。

| Tool | 说明 |
|------|------|
| `countUsers` | 用户总数、启用、禁用、已删除 |
| `getSystemConfig` | 按 key 读取配置摘要；敏感项脱敏或不返回 |
| `getAiKnowledgeStatus` | 知识库索引状态和重建信号 |
| `searchKnowledge` | 新增。检索知识库，返回片段和来源，用于产品说明和数据字典 |

- [ ] 首期工具全部只读。
- [ ] `ai.provider` 继续只返回模型名等脱敏摘要，不返回 API Key。

### 3.4 审计、限流与来源校验

- [ ] 每次 MCP 工具调用写入操作日志，记录用户、工具名、耗时和脱敏摘要。
- [ ] 单次调用超时，并限制返回结果大小。
- [ ] 按用户限流。
- [ ] 校验 `Origin`，拒绝浏览器页面的跨站调用。

### 3.5 访问凭证

- [ ] 开发验证阶段允许使用现有 JWT。
- [ ] 正式交付前增加可撤销的 MCP 访问令牌。
- [ ] 令牌只在创建时显示一次，数据库只存哈希。
- [ ] 令牌绑定用户、过期时间和 `ai.mcp` 权限，支持撤销。

### 3.6 管理端

- [ ] AI 菜单下增加 MCP 页面。
- [ ] 展示端点地址、可用工具和客户端配置示例。
- [ ] 支持创建、查看和撤销访问令牌。

### 3.7 第一期验收

- [ ] 未开启时端点不存在，默认启动不受影响。
- [ ] 匿名请求返回 401，无 `ai.mcp` 权限返回 403。
- [ ] MCP Inspector 和至少一个常用客户端能列出并调用工具。
- [ ] 配置查询不返回 API Key 或其他敏感值。
- [ ] 调用记录能在操作日志中查到。
- [ ] `docker compose` 的 `http://localhost:8080` 入口可以连通。

---

## 4. 第二期：MCP Client

预计 4–5 天。依赖第一期的只读工具边界，但不要求第一期已经对外发布。

### 4.1 连接管理

- [ ] 使用 `spring-ai-mcp` 的底层客户端能力，新增 `AiMcpClientManager`，负责建立、刷新和关闭连接。
- [ ] 不把外部连接只写进启动期 YAML。管理端修改后，由 `AiRuntimeHolder` 刷新运行时。
- [ ] 新增 MCP 连接表，保存名称、URL、传输协议、认证信息、启用状态和允许使用的工具。
- [ ] MySQL 与 PostgreSQL 都提供建表脚本。
- [ ] 认证信息加密存储，接口只返回脱敏值。

### 4.2 工具合并

- [ ] `AiOpenAiClientFactory.createChatClient` 改为接收 `ToolCallback[]`。
- [ ] `AiRuntimeHolder` 合并本地工具和已允许的外部 MCP 工具，再统一包装 `AiObservingToolCallback`。
- [ ] 外部工具名加连接前缀，避免与本地工具重名。
- [ ] 新增 Agent Profile，例如 `connected`。普通助手继续只做 RAG；运维只读 Agent 继续只使用内置只读工具。
- [ ] `AiToolEventSupport` 为外部工具提供通用标签和脱敏摘要。

### 4.3 安全与可用性

- [ ] 外部工具默认全部禁用，由管理员逐个勾选。
- [ ] 连接地址只允许配置过的域名或内网白名单。
- [ ] 外部服务连接失败或超时时，对话给出提示并继续。
- [ ] 限制外部工具数量和单次返回长度。
- [ ] 编辑连接使用 `ai.mcp.manage`。

### 4.4 管理端

- [ ] 支持新增、编辑、启停、删除和测试连接。
- [ ] 展示远端工具列表，并允许勾选。
- [ ] 对话页标明工具来自哪个外部服务。

### 4.5 第二期验收

- [ ] 新增连接并测试通过后，无需重启即可调用。
- [ ] 未勾选的工具不会出现在模型可用工具中。
- [ ] 外部服务宕机或超时时，对话继续并提示原因。
- [ ] 外部工具调用有进度、轨迹和审计。
- [ ] 接口和日志中看不到外部服务凭据。

---

## 5. 第三期：文档、测试与对外说明

预计 1 天。

- [ ] 新增 `docs/development/SPRING_AI_MCP.md`，记录启用方式、端点、权限和客户端接入。
- [ ] 更新 `PRODUCT_OVERVIEW.md`、README 默认开关表，以及 [SPRING_AI_AGENT.md](SPRING_AI_AGENT.md) 的能力边界。
- [ ] 补充单元测试和集成测试。集成测试可用第一期 Server 作为第二期 Client 的被测端。
- [ ] 功能上线后再更新 GitHub About。未上线前不写 MCP。

---

## 6. 后续再考虑

以下内容不进入本次排期：

- 写操作工具。每个操作单独授权，执行前由人确认。
- OAuth 登录，方便更多客户端接入。
- MCP Resources 和 Prompts。
- 2026-07-28 版协议。Spring AI 支持 `MODERN`，但新旧协议不能互通。首期使用兼容面更广的 `STREAMABLE`。

---

## 7. 排期

| 阶段 | 内容 | 估算 |
|------|------|------|
| 第一期 | 只读 Server、权限、审计、访问令牌 | 3–4 天 |
| 第二期 | Client、连接管理、工具合并与白名单 | 4–5 天 |
| 第三期 | 文档、测试、回归 | 1 天 |

合计约 8–10 天，按一名熟悉本仓库的开发者估算。

---

## 8. 实施时填写

| 项 | 值 |
|----|----|
| 第一期完成提交 | |
| 第二期完成提交 | |
| Server 端点最终路径 | `/api/v1/admin/ai/mcp` |
| 已验证的 MCP 客户端 | |
