# 部署说明

## 端口

| 服务 | 地址 |
|------|------|
| 后端（源码 / jar） | `http://localhost:8088` |
| 管理端开发 | `http://localhost:5173/console/` |
| 小程序 H5 开发 | `http://localhost:5174` |
| Docker Compose | `http://localhost:8080/console/`，可用 `XRSIGAN_PORT` 修改 |
| Swagger UI | 开发环境 `http://localhost:8088/swagger-ui.html`，生产关闭 |

改后端端口：`--server.port` 或 `server.port`。

## 环境

- JDK 17+
- Maven 3.8+
- Node.js 20.19+
- PostgreSQL 13+ 或 MySQL 8.0+
- Redis

## 本地源码

`com.appsbj:sigan-*` 已发布到 Maven Central，构建 server 时会自动下载：

```bash
cd XrSigan/XrSigan-server && mvn -DskipTests package
cd ../XrSigan-console && npm ci && npm run build
```

改 [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) 时，先在 core 目录执行 `mvn test install`。

初始化数据库后启动 server（默认 `8088`）：

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_sigan.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_sigan.sql
```

启用 CMS、工作流或 AI 时，再追加执行同目录的 `init_cms.sql`、`init_workflow.sql` 或 `init_ai.sql`。详见 [数据库脚本说明](../db/README.md)。

本地演示账号：`admin` / `aaaaaa`。生产环境请立即修改。

配置入口是 `src/main/resources/application.yml`。共用默认在 `application-common.yml`，本地差异在 `application-dev.yml`，生产差异在 `application-prod.yml`。默认 profile 为 `dev,mysql`。

管理端开发：`XrSigan-console` 执行 `npm run dev`，打开 `http://localhost:5173/console/`。本地官网的「管理入口」会转到该地址；前端没启动时会提示先启动管理端。

小程序端：`XrSigan-mini-prog` 执行 `npm ci && npm run dev:h5`，打开 `http://localhost:5174`。生产部署见下文「小程序与 H5」。

## Docker Compose

### 使用已发布的镜像

```bash
mkdir xrsigan && cd xrsigan
curl -fsSLO https://github.com/mengfanpp/XrSigan/releases/latest/download/docker-compose.yml
docker compose up -d
```

### 从源码构建

```bash
cd XrSigan
docker compose up -d --build
```

core 依赖从 Maven Central 拉取。需要换镜像源时设置 `MAVEN_MIRROR`，例如 `MAVEN_MIRROR=https://maven.aliyun.com/repository/central docker compose build`。

两种方式都访问 `http://localhost:8080/console/`，初始账号 `admin` / `aaaaaa`。小程序 H5 和微信包按下文单独构建部署。

## 小程序与 H5

H5 和微信小程序对接同一套后端 API。H5 登录态使用 HttpOnly Cookie，必须与后端同域，由反向代理把 `/api` 和 `/files` 转到后端。微信小程序使用登录返回的令牌，并必须配置 HTTPS 合法域名。

```bash
cd XrSigan/XrSigan-mini-prog
npm ci
npm run build:h5
# 微信小程序：先在 .env.production.local 填写 VITE_MP_API_BASE_URL 和 AppID
npm run build:mp-weixin
```

H5 产物在 `dist/build/h5`，微信包在 `dist/build/mp-weixin`。Nginx 示例、合法域名和企业版授权失效时的提示见 [XrSigan-mini-prog/README.md](../../../XrSigan-mini-prog/README.md)。

### 配置

在 `docker-compose.yml` 同目录新建 `.env`，修改后执行 `docker compose up -d`。

| 变量 | 默认 | 说明 |
|------|------|------|
| `XRSIGAN_PORT` | `8080` | 对外端口 |
| `POSTGRES_PASSWORD` | `xrsigan` | 数据库密码，首次启动前设置 |
| `REDIS_PASSWORD` | `xrsigan` | Redis 密码，首次启动前设置 |
| `JWT_SECRET` | 自动生成 | 留空时生成随机密钥，保存在 `app-data` 卷 |
| `APP_CMS_ENABLED` | `false` | 开启 CMS，`/` 显示官网首页 |
| `APP_WORKFLOW_ENABLED` | `false` | 开启工作流 |
| `APP_AI_ENABLED` | `false` | 开启 AI 助手 |
| `OPENAI_API_KEY` | 空 | AI 模型密钥，也可在管理端配置 |

其他配置可直接加到 `server.environment`，例如 `SPRING_AI_OPENAI_BASE_URL`、`SPRING_AI_OPENAI_CHAT_MODEL`。

### 数据

| 数据卷 | 容器路径 | 内容 |
|--------|----------|------|
| `db-data` | `/var/lib/postgresql/data` | 数据库 |
| `app-data` | `/data` | 上传文件 `uploads/`、知识库文件 `ai-knowledge-uploads/`、向量索引 |

首次启动时，后端会自动执行镜像内的 `init_sigan.sql`。之后开启可选模块，也会自动执行对应的初始化脚本。`docker compose down` 会保留数据卷，`docker compose down -v` 会删除全部数据。

升级时下载新版本的 `docker-compose.yml` 覆盖旧文件，再执行 `docker compose up -d`。

### 发布镜像

修改 `XrSigan-server/pom.xml` 的版本号后推送同名 tag（如 `v2.2.0`），`.github/workflows/release.yml` 会：

1. 检查 tag 与 pom 版本一致，运行后端测试。
2. 构建 amd64 和 arm64 镜像，推到 `ghcr.io/<owner>/xrsigan-server` 和 `xrsigan-console`。
3. 用发布的镜像跑一遍冒烟测试。
4. 创建 GitHub Release，附上自动生成的更新说明和 `docker-compose.yml`。

首次发布后，需要在 GitHub 的 Packages 设置里把两个镜像设为 Public，其他人才能免登录拉取。

## 数据目录与版本号

直接运行 jar 时，上传文件和知识库文件默认在 `~/.xrsigan/`，可用环境变量 `XRSIGAN_DATA_DIR` 修改。

管理端显示的版本号取自构建时的 `pom.xml`。需要自定义时，在系统设置里填写 `system.version`，留空则跟随构建版本。

## 生产注意

- 启动时激活生产 profile，例如 `--spring.profiles.active=prod,mysql` 或 `prod,postgresql`
- 用环境变量覆盖 `JWT_SECRET`、数据库密码和 Redis 配置
- 将 `app.cors.allowed-origin-patterns` 改为具体域名
- 生产 profile 会关闭 Swagger
- CMS / 工作流 / AI 默认关闭，按需打开
