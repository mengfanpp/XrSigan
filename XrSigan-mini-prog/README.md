# XrSigan-mini-prog

XrSigan 的移动端，基于 uni-app 和 Vue 3，一套代码构建微信小程序和 H5。

## 功能

- 首页、登录、我的。未登录也能浏览首页和条款。
- 账号密码登录，按后台配置显示图形验证码，密码在前端做 SHA-256 后提交。
- 登录令牌自动续期。被其他设备挤下线、账号被禁用或登录过期时回到登录页并说明原因。
- 密码过期时强制修改密码。
- 通过邮箱找回密码。
- 查看和编辑个人信息、修改密码、退出登录。
- 条款与规则列表和详情，内容来自管理端「条款与规则」。
- CMS 开启后，首页展示 Banner、站点介绍和最新资讯，并可浏览资讯列表与详情、常见问题、关于我们和联系我们。CMS 关闭时这些入口会隐藏。
- 清除缓存、关于页。

## 本地开发

需要 Node.js 20.19+，并先启动 `XrSigan-server`（默认 `8088`）。

```bash
npm ci
npm run dev:h5          # http://localhost:5174
npm run dev:mp-weixin   # 用微信开发者工具导入 dist/dev/mp-weixin
```

演示账号 `admin` / `aaaaaa`，只在开发模式下显示在登录页。

后端地址不同或需要真机调试时，新建 `.env.development.local` 覆盖配置：

```ini
DEV_PROXY_TARGET=http://localhost:8080
VITE_MP_API_BASE_URL=http://192.168.1.10:8088
VITE_MP_WEIXIN_APPID=wx1234567890abcdef
```

`VITE_MP_WEIXIN_APPID` 留空时使用游客模式。

## 构建

```bash
npm run build:h5          # 输出 dist/build/h5
npm run build:mp-weixin   # 输出 dist/build/mp-weixin
npm test
```

H5 默认请求同域的 `/api`，由 Nginx 托管静态文件并代理 `/api` 和 `/files`。页面使用 hash 路由，可以放在任意子路径下。

构建微信小程序前，在 `.env.production.local` 中填写：

```ini
VITE_MP_API_BASE_URL=https://api.example.com
VITE_MP_WEIXIN_APPID=wx1234567890abcdef
```

并把该域名加入微信公众平台的 request 合法域名。Banner 和文章封面如果使用外链图片，还要把对应域名加入 downloadFile 合法域名。

## 权限

个人信息的完整字段、编辑资料和修改密码复用 `/api/v1/admin/profile`，分别需要 `profile.read`、`profile.update`、`profile.password` 权限。超级管理员默认拥有，其他用户需要在管理端给角色授权。没有这些权限的用户仍可登录，只能查看基本信息。

## 目录

```
src/
  api/          接口
  components/   通用组件，按 easycom 规则自动引入
  composables/  登录校验、密码策略
  pages/        页面
  store/        Pinia 状态
  styles/       全局样式
  utils/        请求、会话、导航、SHA-256、富文本清洗
test/           单元测试
```

新增需要登录的页面时，在 `src/utils/nav.js` 的 `ROUTES` 中登记，并在页面 `onLoad` 里调用 `requireLogin`。
