# XrSigan Console

XrSigan 管理端 SPA（Vue 3 + Vite + Naive UI）。

## 开发

需要 Node.js ≥ 20.19。

```bash
npm ci
npm run dev
```

开发地址：`http://localhost:5173/console/`。Vite 会把 `/api`、`/files` 代理到 `DEV_PROXY_TARGET`（默认 `http://localhost:8088`）。本地打开官网后，点「管理入口」会转到这个地址；前端没启动时，后端会提示先执行 `npm run dev`。

## 生产构建

```bash
npm ci
npm run build
```

`base` 为 `/console/`。生产环境通常由 Nginx 托管静态资源，并把 `/api/`、`/files/` 反代到 `XrSigan-server`。

## 许可证

Apache License 2.0。TinyMCE 以 `license_key: 'gpl'` 自托管。
