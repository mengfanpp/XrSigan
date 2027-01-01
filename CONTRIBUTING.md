# 贡献指南

感谢关注 XrSigan。

## 开发环境

- JDK 17+
- Maven 3.8+
- Node.js 20.19+
- MySQL 或 PostgreSQL，以及 Redis

只构建本仓库时，Maven 会从 Central 拉取 `com.appsbj:sigan-*`：

```bash
git clone https://github.com/mengfanpp/XrSigan.git

cd XrSigan/XrSigan-server && mvn -DskipTests package
cd ../XrSigan-console && npm ci && npm run build
cd ../XrSigan-mini-prog && npm ci && npm test && npm run build:h5
```

修改核心库时，先 clone [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) 并执行 `mvn test install`。GitHub Actions 按 `XrSigan-server/pom.xml` 中的版本从 Maven Central 拉取核心库，所以核心库改动要先发布到 Central，再在本仓库升级对应版本。

本地开发默认后端 `8088`，管理端 `http://localhost:5173/console/`，小程序 H5 `http://localhost:5174`。

## 提交

1. 从 `main` 拉出分支。
2. 保持改动聚焦，提交说明写清原因。
3. 后端改动尽量补测试；前端改动至少保证 `npm run build` 通过。
4. 不要提交密钥、License 文件或本机配置。

## CI 与发布

推送到 `main` 或提交 PR 时，CI 会运行后端测试、构建管理端和小程序，并用 Compose 启动整套服务做冒烟测试。本地可以这样复现：

```bash
(cd XrSigan-mini-prog && npm ci && npm test && npm run build:h5 && VITE_MP_API_BASE_URL=https://example.com npm run build:mp-weixin)
export COMPOSE_PROJECT_NAME=xrsigan-smoke XRSIGAN_PORT=18080
docker compose up -d --build --wait
.github/scripts/smoke-test.sh
docker compose down -v
```

发布新版本时，先修改 `XrSigan-server/pom.xml` 中的版本号，再推送同名 tag（如 `v2.2.0`）。发布流程会构建镜像推到 `ghcr.io`，并创建附带 `docker-compose.yml` 的 GitHub Release。

## 安全问题

请按 [SECURITY.md](SECURITY.md) 私下报告，不要开公开 Issue。
