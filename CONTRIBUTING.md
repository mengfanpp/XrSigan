# 贡献指南

感谢关注 XrSigan。

## 开发环境

- JDK 17+
- Maven 3.8+
- Node.js 20.19+
- MySQL 或 PostgreSQL，以及 Redis

先安装公共库，再构建本仓库：

```bash
git clone https://github.com/mengfanpp/XrSigan-core.git
git clone https://github.com/mengfanpp/XrSigan.git

cd XrSigan-core && mvn test install
cd ../XrSigan/XrSigan-server && mvn -DskipTests package
cd ../XrSigan-console && npm ci && npm run build
```

GitHub Actions 会按同样顺序构建两仓。两个仓仍为 Private 时，产品仓 workflow 需要仓库密钥 `XRSIGAN_CORE_READ_TOKEN` 才能检出 `XrSigan-core`；两仓改为 Public 后，默认 `GITHUB_TOKEN` 即可。

本地开发默认后端 `8088`，管理端 `http://localhost:5173/console/`。

## 提交

1. 从 `main` 拉出分支。
2. 保持改动聚焦，提交说明写清原因。
3. 后端改动尽量补测试；前端改动至少保证 `npm run build` 通过。
4. 不要提交密钥、License 文件或本机配置。

## 安全问题

请按 [SECURITY.md](SECURITY.md) 私下报告，不要开公开 Issue。
