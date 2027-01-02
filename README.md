# XrSigan

XrSigan 是一套 Spring Boot 管理端底座：REST API、Vue 管理端、小程序端，以及可选的官网 CMS 与工作流。

`Xr` 取自「祥瑞广泽」，`Sigan` 取自《诗经·小雅·斯干》，寓意先立基础，再建设业务。

本仓库是社区版，使用 Apache-2.0 许可证。

## 技术栈

| 项目 | 版本 |
|------|------|
| Spring Boot | 4.2.1，与 [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) 2.x 对齐 |
| Java | 17+ |
| 管理端 | Vue 3 |
| 数据库 | MySQL 8.0+ 或 PostgreSQL 13+ |

## 仓库

| 仓库 | 内容 |
|------|------|
| [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) | 公共 Java 库 |
| [XrSigan](https://github.com/mengfanpp/XrSigan) | 本仓库：`XrSigan-server` + `XrSigan-console` + `XrSigan-mini-prog` |

## 目录

```
XrSigan-server/    后端：/api/v1/** 与官网门户
XrSigan-console/   管理端 SPA，部署路径 /console/
XrSigan-mini-prog/ 小程序端，支持微信小程序和 H5
docker-compose.yml 从源码构建并启动整套服务
```

## 快速开始

装好 Docker 和 Docker Compose 后，下载最新发布的 Compose 文件即可启动：

```bash
mkdir xrsigan && cd xrsigan
curl -fsSLO https://github.com/mengfanpp/XrSigan/releases/latest/download/docker-compose.yml
docker compose up -d
```

浏览器打开 `http://localhost:8080/console/`，初始账号 `admin` / `aaaaaa`，登录后请立即修改密码。

镜像发布在 `ghcr.io/mengfanpp/xrsigan-server` 和 `ghcr.io/mengfanpp/xrsigan-console`，支持 amd64 和 arm64。数据库在首次启动时自动初始化。数据库、上传文件和知识库文件都保存在数据卷里，重建容器不会丢失。

## 源码构建

需要 JDK 17+、Maven 3.8+、Node.js 20.19+。

公共库 `com.appsbj:sigan-*` 已发布到 [Maven Central](https://repo1.maven.org/maven2/com/appsbj/)。只构建本仓库时，Maven 会直接拉取这些依赖：

```bash
git clone https://github.com/mengfanpp/XrSigan.git

cd XrSigan/XrSigan-server && mvn -DskipTests package
cd ../XrSigan-console && npm ci && npm run build
```

修改 [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) 时，先在 core 目录执行 `mvn test install`。本机已安装的同版本会优先于 Central。

本地开发时，先启动数据库与 Redis，再启动 server（默认 `8088`）和 console（`npm run dev`，访问 `http://localhost:5173/console/`）。

小程序端在 `XrSigan-mini-prog` 目录执行 `npm ci && npm run dev:h5`，访问 `http://localhost:5174`。生产部署、微信小程序的调试和构建见 [XrSigan-mini-prog/README.md](XrSigan-mini-prog/README.md)。

默认演示账号仅用于本地开发：`admin` / `aaaaaa`。生产环境请立即修改。

## 文档

从 [文档目录](XrSigan-server/docs/README.md) 进入。常用入口：

| 文档 | 说明 |
|------|------|
| [架构概览](XrSigan-server/docs/development/ARCHITECTURE.md) | 仓库划分、请求链路、可选模块和扩展点 |
| [部署说明](XrSigan-server/docs/launch/DEPLOYMENT.md) | 端口、源码、Compose、小程序部署和生产注意 |
| [数据库脚本说明](XrSigan-server/docs/db/README.md) | MySQL 与 PostgreSQL 初始化 |
| [CMS](XrSigan-server/docs/features/CMS.md) | 官网门户，默认关闭 |
| [工作流](XrSigan-server/docs/features/工作流.md) | 审批流程，默认关闭 |
| [AI 助手](XrSigan-server/docs/development/SPRING_AI_AGENT.md) | 对话、知识库和工具调用，默认关闭 |
| [API 响应格式](XrSigan-server/docs/api/API%20响应格式说明.md) | 统一 JSON 结构 |
| [登录会话说明](XrSigan-server/docs/api/登录会话说明.md) | Cookie 会话、刷新和退出 |
| [小程序端](XrSigan-mini-prog/README.md) | 微信小程序和 H5 |
| [贡献指南](CONTRIBUTING.md) | 本地构建、CI 和发版 |

本地源码启动后，开发环境 Swagger UI：`http://localhost:8088/swagger-ui.html`。生产环境会关闭。

## 用 Docker Compose 从源码构建

```bash
cd XrSigan
docker compose up -d --build
```

浏览器打开 `http://localhost:8080/console/`。端口、数据库密码和可选模块通过同目录的 `.env` 配置，参考 [.env.example](.env.example)。

CMS 默认关闭，此时 `/` 会跳转到管理端。启用 CMS 后，官网由 `XrSigan-server` 提供。H5 和微信小程序按 [小程序说明](XrSigan-mini-prog/README.md) 单独构建部署。

## 默认开关

| 配置 | 默认 |
|------|------|
| `app.cms.enabled` | `false` |
| `app.workflow.enabled` | `false` |
| `app.ai.enabled` | `false` |
| `spring.ai.model.chat` | `none` |

启用 AI 时再配置模型与 API Key。未配置时服务仍可启动。

## 社区版与企业版

两个版本的业务功能相同，企业版在此基础上增加离线授权和交付支持。

| 项目 | 社区版 | 企业版 |
|------|--------|--------|
| 用户权限、账号安全、系统管理、文件上传 | ✅ | ✅ |
| 官网 CMS、工作流、AI 助手（按需开启） | ✅ | ✅ |
| 离线授权校验、自助激活与续期 | — | ✅ |
| 获取方式 | GitHub 公开源码 | 厂商提供运行包和授权文件 |
| 技术支持 | GitHub Issues | 按商业约定提供 |

详见 [社区版与企业版对比](XrSigan-server/docs/features/COMMUNITY_VS_ENTERPRISE.md)。

## 许可证

Apache License 2.0。管理端富文本编辑器 TinyMCE 以 GPL 方式自托管，见 `XrSigan-console` 依赖声明。
