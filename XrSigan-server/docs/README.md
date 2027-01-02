# 文档

从这里进入 XrSigan 社区版文档。快速启动见仓库根目录 [README](../../README.md)。

## 先看这些

| 文档 | 说明 |
|------|------|
| [架构概览](development/ARCHITECTURE.md) | 仓库、请求链路、可选模块和扩展点 |
| [部署说明](launch/DEPLOYMENT.md) | 端口、源码、Compose、小程序部署和生产注意 |
| [社区版与企业版对比](features/COMMUNITY_VS_ENTERPRISE.md) | 功能相同，企业版增加离线授权和交付支持 |
| [贡献指南](../../CONTRIBUTING.md) | 本地构建、CI 和发版 |

本地源码启动后，开发环境 Swagger UI 在 `http://localhost:8088/swagger-ui.html`。生产 profile 会关闭它。

## 功能

| 文档 | 说明 |
|------|------|
| [CMS](features/CMS.md) | 官网 CMS，默认关闭 |
| [工作流](features/工作流.md) | 审批流程，默认关闭 |
| [AI 助手](development/SPRING_AI_AGENT.md) | 对话、知识库和只读工具，默认关闭 |

## 数据库

| 文档 | 说明 |
|------|------|
| [数据库脚本说明](db/README.md) | MySQL / PostgreSQL 初始化脚本 |
| [SCHEMA.md](db/SCHEMA.md) | 表和字段说明 |

## API 与安全

| 文档 | 说明 |
|------|------|
| [API 响应格式说明](api/API%20响应格式说明.md) | 统一响应结构 |
| [API 测试指南](api/API测试指南.md) | 登录和调用示例 |
| [登录会话说明](api/登录会话说明.md) | Cookie 会话、刷新和退出 |
| [登录防护说明](security/登录防护说明.md) | 验证码、限流和锁定 |
| [CSRF 说明](security/CSRF说明.md) | Cookie 会话下的 CSRF 约束 |
| [异常处理说明](development/异常处理说明.md) | 未捕获异常怎么返回 |
| [状态字段说明](development/状态字段说明.md) | `status` 取值 |

## AI 助手

默认关闭。打开后见：

| 文档 | 说明 |
|------|------|
| [SPRING_AI_AGENT.md](development/SPRING_AI_AGENT.md) | RAG、Tool 与 Agent |
| [SPRING_AI_SETTINGS.md](development/SPRING_AI_SETTINGS.md) | 管理端改模型和 Key |
| [SPRING_AI_KNOWLEDGE.md](development/SPRING_AI_KNOWLEDGE.md) | 知识库 |

## 前端

| 文档 | 说明 |
|------|------|
| [XrSigan-console](../../XrSigan-console/README.md) | 管理端开发与构建 |
| [XrSigan-mini-prog](../../XrSigan-mini-prog/README.md) | 微信小程序和 H5 |
