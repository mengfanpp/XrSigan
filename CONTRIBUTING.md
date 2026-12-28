# 贡献指南

感谢关注 XrSigan。

## 开发环境

- JDK 17+
- Maven 3.8+
- Node.js 20.19+
- MySQL 或 PostgreSQL，以及 Redis

只构建本仓库时，Maven 会从 Central 拉取 `com.appsbj:sigan-* :2.0.0`：

```bash
git clone https://github.com/mengfanpp/XrSigan.git

cd XrSigan/XrSigan-server && mvn -DskipTests package
cd ../XrSigan-console && npm ci && npm run build
```

修改核心库时，先 clone [XrSigan-core](https://github.com/mengfanpp/XrSigan-core) 并执行 `mvn test install`。GitHub Actions 仍检出 core 源码再安装，用来验证当前提交，而不是已发布的 jar。

本地开发默认后端 `8088`，管理端 `http://localhost:5173/console/`。

## 提交

1. 从 `main` 拉出分支。
2. 保持改动聚焦，提交说明写清原因。
3. 后端改动尽量补测试；前端改动至少保证 `npm run build` 通过。
4. 不要提交密钥、License 文件或本机配置。

## 安全问题

请按 [SECURITY.md](SECURITY.md) 私下报告，不要开公开 Issue。
