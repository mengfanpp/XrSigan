# 部署说明

## 环境

- JDK 17+
- Maven 3.8+
- Node.js 20.19+
- PostgreSQL 13+ 或 MySQL 8.0+
- Redis

## 本地源码

`com.appsbj:sigan-* :2.0.0` 已发布到 Maven Central，构建 server 时会自动下载：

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

本地演示账号：`admin` / `aaaaaa`。生产环境请立即修改。

配置入口是 `src/main/resources/application.yml`。共用默认在 `application-common.yml`，本地差异在 `application-dev.yml`，生产差异在 `application-prod.yml`。默认 profile 为 `dev,mysql`。

管理端开发：`XrSigan-console` 执行 `npm run dev`，打开 `http://localhost:5173/console/`。

## Docker Compose

镜像内仍从源码构建 core，所以两个仓库要并列放置：

```bash
cd XrSigan
docker compose up --build
```

浏览器打开 `http://localhost:8080/console/`。

## 生产注意

- 启动时激活生产 profile，例如 `--spring.profiles.active=prod,mysql` 或 `prod,postgresql`
- 用环境变量覆盖 `JWT_SECRET`、数据库密码和 Redis 配置
- 将 `app.cors.allowed-origin-patterns` 改为具体域名
- 生产 profile 会关闭 Swagger
- CMS / 工作流 / AI 默认关闭，按需打开
