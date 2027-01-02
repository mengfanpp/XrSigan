# 架构概览

XrSigan 是管理端底座：先提供登录、权限、系统管理和文件能力，再按需打开官网 CMS、工作流和 AI 助手。业务代码加在本仓库的后端和管理端上，公共能力来自已发布的 `XrSigan-core`。

## 仓库与进程

| 部分 | 位置 | 职责 |
|------|------|------|
| 公共库 | [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) | 用户、权限、安全、系统、工作流与工具。制品 `com.appsbj:sigan-*` 发布在 Maven Central |
| 后端 | `XrSigan-server` | `/api/v1/**`、文件访问、可选官网门户。默认端口 `8088` |
| 管理端 | `XrSigan-console` | Vue 3 SPA，部署路径 `/console/`。开发端口 `5173` |
| 小程序端 | `XrSigan-mini-prog` | uni-app，一套代码构建微信小程序和 H5。H5 开发端口 `5174` |
| 企业叠加 | 私有仓 `XrSigan-enterprise` | 不改社区源码。在社区包上增加离线授权校验 |

本地开发时，管理端和小程序 H5 把 `/api`、`/files` 代理到后端。Docker Compose 对外只暴露管理端入口（默认 `8080`）：`/console/` 由 Nginx 提供静态文件，其余路径转到后端。

```text
浏览器 /console/  ──►  console（Nginx 或 Vite）
微信小程序 / H5   ──►  /api、/files
官网访客          ──►  /  （CMS 开启时）
                         │
                         ▼
                   XrSigan-server
                    │    │    │
                    ▼    ▼    ▼
                 数据库  Redis  上传与知识库文件
```

数据库可用 MySQL 8+ 或 PostgreSQL 13+。Compose 默认使用 PostgreSQL，并在空库上自动执行初始化脚本。

## 请求怎么走

`/api/**` 走无状态 JWT 链，门户页和静态资源走另一条公开链。

```text
请求
  → RequestGate          社区版默认放行；企业版在此校验授权
  → 登录防护
  → JWT                  先读 Authorization: Bearer，没有再读 HttpOnly Cookie
  → 密码过期检查
  → PermissionFilter     管理端接口按权限拦截
  → Controller
```

管理端和小程序登录后使用 HttpOnly Cookie（`xrsigan_access`、`xrsigan_refresh`）。旧客户端仍可带 `Authorization` 头。Refresh Token 不能当 Access Token 用。细节见 [登录会话说明](../api/登录会话说明.md)。

公开接口包括登录与验证码、`/api/v1/public/**`、条款、行政区划。CMS 开启后，`/api/v1/cms/**` 也对未登录访客开放。管理功能在 `/api/v1/admin/**`，需要登录和对应权限。当前用户信息在 `/api/v1/users/me`。

CMS 上传的文件可通过 `/files/{id}` 公开访问，其余文件需要登录。业务 JSON 接口返回 `success` / `message` / `data` / `errorCode`，见 [API 响应格式说明](../api/API%20响应格式说明.md)。

开发环境可打开 Swagger UI：`http://localhost:8088/swagger-ui.html`。生产 profile 会关闭它。

## 默认能力与可选模块

默认开启：用户、角色、权限、组织、登录与账号安全、系统配置、操作日志、标签、行政区划、条款、文件上传。

| 开关 | 默认 | 打开后多出来的部分 |
|------|------|--------------------|
| `app.cms.enabled` | `false` | 官网门户、CMS 管理接口、小程序内容入口。关闭时 `/` 跳到管理端 |
| `app.workflow.enabled` | `false` | Flowable 审批、流程配置与待办 |
| `app.ai.enabled` | `false` | 管理端对话、知识库和只读工具。还需要配置模型；未配置时服务仍可启动 |

可选模块的 Controller 带启用条件，关闭时不会注册。Compose 用 `.env` 里的 `APP_CMS_ENABLED`、`APP_WORKFLOW_ENABLED`、`APP_AI_ENABLED` 对应上述开关。

启用步骤：

- CMS：[CMS.md](../features/CMS.md)
- 工作流：[工作流.md](../features/工作流.md)
- AI：[SPRING_AI_AGENT.md](SPRING_AI_AGENT.md)、[SPRING_AI_SETTINGS.md](SPRING_AI_SETTINGS.md)

## 公共库怎么拆

产品仓依赖已发布版本，不必先编译 core。改 core 时在 core 目录执行 `mvn test install`，本机同版本会优先于 Central。

| 模块 | 作用 |
|------|------|
| `sigan-base` | 公共 DTO、基础实体 |
| `sigan-security-api` / `sigan-security` | JWT、Cookie 会话、权限过滤、登录防护。`RequestGate` 是授权扩展点 |
| `sigan-user-api` / `sigan-user` | 用户、角色、组织 |
| `sigan-system` | 系统配置等 |
| `sigan-workflow` | 工作流 |
| `sigan-web` | Web 过滤器、操作日志等 |
| `sigan-util-*` | Redis、HTTP、JSON、邮件、加密等工具 |

CMS、AI、文件存储和 REST 控制器在产品仓 `XrSigan-server` 里，不在 core。

## 扩展时改哪里

- 新的管理接口：放在 `/api/v1/admin/**`，并补上权限定义，让 `PermissionFilter` 能识别。
- 管理端页面：`XrSigan-console`，按现有路由和权限按钮的写法接入。
- 小程序页面：`XrSigan-mini-prog`，需要登录的路由在 `src/utils/nav.js` 登记。
- 表结构：同时改 MySQL 与 PostgreSQL 的 `init_*.sql`，并更新 [SCHEMA.md](../db/SCHEMA.md)。
- 企业授权：实现 `RequestGate`，由企业仓叠加，社区包保持默认放行。

本地启动、端口、Compose 和生产注意见 [部署说明](../launch/DEPLOYMENT.md)。
