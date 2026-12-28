# XrSigan 产品概述（AI 知识库）

本文供管理端 AI 助手检索使用。回答须以本文与同库其他文档为准，不得臆造无关产品能力。

## 它是什么

XrSigan 是一套 **Java / Spring Boot 企业级 Web 管理端底座**。名称中 `Xr` 取自「祥瑞广泽」，`Sigan` 取自《诗经·小雅·斯干》，寓意先立基础，再建设业务。

典型组成：

- **XrSigan-server**：REST API 与可选官网门户
- **XrSigan-core**：可复用模块（安全、用户、权限、存储等）
- **XrSigan-console**：管理端 SPA（Vue 3 + Vite + Naive UI），通过 JWT 调用 `/api/v1/**`

当前技术栈大致为 Spring Boot 4.x、JPA、MySQL/PostgreSQL、Redis、Spring Security + JWT。

## 核心能力（管理端）

- **认证与安全**：登录、验证码、登录防护、JWT Access/Refresh、单会话、RBAC 权限
- **用户与组织**：用户、角色、权限、组织机构树
- **系统设置**：系统配置、登录限流、单会话策略等
- **文件上传**：本地或阿里云 OSS 等存储抽象
- **操作审计**：操作日志查询与导出
- **条款规则、标签、行政区划** 等通用能力

## 可选模块

- **CMS / 官网门户**（`app.cms.enabled`）：站点设置、菜单、单页、文章、Banner、 FAQ、友情链接；前台 `/`、`/articles` 等。默认关闭。
- **流程管理 / 工作流**（`app.workflow.enabled`）：审批流程配置 + Flowable 引擎 + 待办任务。默认关闭。
- **AI 助手**（`app.ai.enabled`）：管理端对话；可配合文档 RAG。默认关闭。

## 管理端入口

- 管理端为 **XrSigan-console** SPA，部署路径 `/console/`
- API 前缀 `/api/v1/admin/**`，鉴权为 Bearer JWT
- 开发时 console 通过 Vite 代理把 `/api` 转到后端（如 `8088`）

## 明确不是什么

- 不是前端脚手架生成器
- 不是「一键创建 Vue/React/Vite 项目」的工具
- 没有「模板市场一键生成前端项目」这类产品定位

## 数据字典

表用途、关键字段与关联见知识库 `SCHEMA.md`（及仓库 `docs/db/SCHEMA.md`）。
