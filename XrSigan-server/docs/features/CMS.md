# 官网 CMS

CMS 提供官网门户和后台内容管理。默认关闭（`app.cms.enabled: false`）。关闭时 `/` 跳到管理端。

## 启用

源码或 jar 启动时：

1. 设置 `app.cms.enabled=true`。需要官网占根路径时，同时设 `app.portal.serves-home=true`。
2. 在已初始化的库上执行 `init_cms.sql`（MySQL 或 PostgreSQL）。开发环境 `ddl-auto=update` 也可能自动建表，生产以脚本为准。
3. 重启。侧边栏出现「网站管理」。无 CMS 数据时，`CmsSeedInitializer` 会写入示例站点、菜单、页面、文章、Banner、FAQ 和友情链接。

Docker Compose 把 `.env` 里的 `APP_CMS_ENABLED=true` 打开即可，启动时会自动执行 CMS 脚本。

关闭并清库：先关开关，再执行 `drop_cms_tables.sql`。

## 访问地址

| 入口 | URL |
|------|-----|
| 官网首页 | `/`（CMS 开启且 `serves-home=true`） |
| 管理后台 | `/console/` |
| 旧链接 | `/portal/**` 跳到对应根路径 |

`serves-home=false` 时，`/` 仍跳到 `app.home.redirect`（默认 `/console/`），`/about`、`/contact` 等门户页仍可访问。

前台页面：`/`、`/about`、`/contact`、`/faq`、`/links`、`/sitemap`、`/page/{slug}`、`/articles`、`/articles/{slug}`、`/sitemap.xml`。

## 后台模块

| 模块 | 路径 |
|------|------|
| 站点设置 | `/console/cms/site-settings` |
| 菜单 | `/console/cms/menus` |
| 单页 | `/console/cms/pages` |
| 文章 | `/console/cms/articles` |
| Banner | `/console/cms/banners` |
| 常见问题 | `/console/cms/faqs` |
| 友情链接 | `/console/cms/links` |

图片走上传目录，通过 `/files/{id}` 访问。CMS 文件可匿名读取，其他模块的文件需要登录。菜单、Banner 和友情链接只接受站内路径，以及 `http`、`https`、`mailto`。

站点设置存在 `system_configs`：`cms.site.basic`、`cms.site.contact`、`cms.site.seo`、`cms.site.legal`。

## 公开只读接口

CMS 开启后，未登录也可访问 `/api/v1/cms/**`。`/api/v1/public/branding` 返回 `cmsEnabled`，小程序据此显示内容入口。

| 接口 | 说明 |
|------|------|
| `GET /api/v1/cms/site` | 站点名称、标语、联系方式和版权 |
| `GET /api/v1/cms/banners` | 已发布 Banner |
| `GET /api/v1/cms/articles` | 已发布文章列表。支持 `category`、`page`、`size` |
| `GET /api/v1/cms/articles/latest` | 最新文章，`limit` 默认 5 |
| `GET /api/v1/cms/articles/{slug}` | 文章详情，正文已消毒 |
| `GET /api/v1/cms/pages` | 已发布单页列表 |
| `GET /api/v1/cms/pages/{slug}` | 单页详情，正文已消毒 |
| `GET /api/v1/cms/faqs` | 已发布常见问题 |

## 代码位置

- 领域：`com.appsbj.sigan.cms`
- 后台接口：`controller.api.admin.cms`
- 公开接口：`CmsPublicController`
- 门户：`controller.portal`，模板 `templates/portal/**`
