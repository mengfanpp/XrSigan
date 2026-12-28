# 部署说明

## 环境

- JDK 17+
- Maven 3.8+
- Node.js 20.19+
- PostgreSQL 13+ 或 MySQL 8.0+
- Redis

## 本地源码

先安装 [XrSigan-core](https://github.com/mengfanpp/XrSigan-core)，再构建本仓库：

```bash
cd XrSigan-core && mvn -DskipTests install
cd ../XrSigan/XrSigan-server && mvn -DskipTests package
cd ../XrSigan-console && npm ci && npm run build
```

初始化数据库后启动 server（默认 `8088`）：

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_starter.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_starter.sql
```

本地演示账号：`admin` / `aaaaaa`。生产环境请立即修改。

管理端开发：`XrSigan-console` 执行 `npm run dev`，打开 `http://localhost:5173/console/`。

## Docker Compose

两个仓库并列放置后：

```bash
cd XrSigan
docker compose up --build
```

浏览器打开 `http://localhost:8080/console/`。

## 生产注意

- 用环境变量覆盖 `JWT_SECRET`、数据库密码和 Redis 配置
- 将 `app.cors.allowed-origin-patterns` 改为具体域名
- 关闭或限制 Swagger
- CMS / 工作流 / AI 默认关闭，按需打开
