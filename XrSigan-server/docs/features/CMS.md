# CMS 模块说明

## 概述

XrSigan 内置可选的官网 CMS 能力，用于快速启动客户官网/产品站项目。

**默认关闭**（`app.cms.enabled: false`）。启用步骤见 [CMS_MODULE.md](../db/CMS_MODULE.md)。

## 访问地址

| 入口 | URL |
|------|-----|
| 官网首页 | `/`（需 `app.cms.enabled=true` 且 `app.portal.serves-home=true`） |
| 管理后台 | `/console/` |
| 旧版链接（自动跳转） | `/portal/**` → 对应根路径 |

## 路由配置

`application-common.yml`：

```yaml
app:
  cms:
    enabled: true         # 模块总开关
  portal:
    base-path: /          # 官网在根路径；改回 /portal 可恢复旧前缀
    serves-home: true     # / 由官网首页承接
  home:
    redirect: /console/    # serves-home=false 时，/ 重定向到此（默认管理后台）
```

`base-path: /` 且 `serves-home: false` 时：`/` 重定向到 `app.home.redirect`，其余门户页（`/about`、`/contact` 等）仍可访问。

## 后台模块

| 模块 | 路径 |
|------|------|
| 站点设置（SEO、版权、ICP、联系方式） | `/console/cms/site-settings` |
| 菜单管理 | `/console/cms/menus` |
| 单页管理 | `/console/cms/pages` |
| 文章管理 | `/console/cms/articles` |
| Banner 管理 | `/console/cms/banners` |
| 常见问题 | `/console/cms/faqs` |
| 友情链接 | `/console/cms/links` |

图片上传保存在本地上传目录，通过 `/files/{id}` 访问；Banner 与文章封面支持本地上传或粘贴外链 URL。CMS 上传的文件可匿名访问，其他业务模块的文件需要登录。菜单、Banner 和友情链接只接受站内路径，以及 `http`、`https`、`mailto` 地址。

## 前台页面

- `/` 首页
- `/about` 关于我们
- `/contact` 联系我们
- `/faq` 常见问题
- `/links` 友情链接
- `/sitemap` 网站地图（HTML）
- `/page/{slug}` 自定义单页
- `/articles` 资讯列表（支持分类：news / notice / article）
- `/articles/{slug}` 文章详情
- `/sitemap.xml` XML 站点地图（供搜索引擎抓取）

## 公开只读接口

CMS 开启后，未登录也可访问 `/api/v1/cms/**`。`/api/v1/public/branding` 会返回 `cmsEnabled`，客户端据此决定是否展示内容入口。

| 接口 | 说明 |
|------|------|
| `GET /api/v1/cms/site` | 站点名称、标语、联系方式和版权信息 |
| `GET /api/v1/cms/banners` | 已发布 Banner，默认首页位置 |
| `GET /api/v1/cms/articles` | 已发布文章列表，不含正文。支持 `category`、`page`、`size`。未知分类返回 400 |
| `GET /api/v1/cms/articles/latest` | 最新文章，`limit` 默认 5 |
| `GET /api/v1/cms/articles/{slug}` | 文章详情，正文已做 HTML 清洗。不存在时返回 404 |
| `GET /api/v1/cms/pages` | 已发布单页列表 |
| `GET /api/v1/cms/pages/{slug}` | 单页详情，正文已做 HTML 清洗。不存在时返回 404 |
| `GET /api/v1/cms/faqs` | 已发布常见问题 |

小程序在 CMS 开启时使用这些接口展示首页内容、资讯、单页和常见问题。

## 站点设置存储

站点设置保存在 **`system_configs`** 表中，按粒度拆成 4 条 JSON 配置（`value_type = JSON`）：

| config_key | 内容 |
|------------|------|
| `cms.site.basic` | 站点名称、URL、Logo、标语、公司名 |
| `cms.site.contact` | 电话、邮箱、地址、微信、地图 |
| `cms.site.seo` | 默认 SEO meta、OG 图、author/robots/content-language、Google Analytics、其他统计代码、百度/360 站长验证码 |
| `cms.site.legal` | 版权年份、ICP 备案、公安备案 |

后台 **站点设置** 页面（`/console/cms/site-settings`）以 Tab 分 4 块（基本信息 / 联系方式 / 版权与备案 / SEO 设置），一次提交保存全部；保存时 Service 层拆/写上述 JSON，前台读取时合并为 `CmsSiteSettings` 视图对象。

## 版权与备案

在 **站点设置 → 版权与备案** 中配置：

- 公司全称、版权起始/结束年（页脚显示 `Copyright © 公司名 2014-2025`）
- ICP 备案号与链接（如 `京ICP备 xxxx 号`）
- 公安备案（可选）

## 种子数据

首次启动且无 CMS 数据时，`CmsSeedInitializer` 自动写入示例站点、菜单、关于我们/联系我们页面、示例文章/Banner、FAQ 与友情链接。

**已有数据库**：若菜单链接仍为 `/portal/...`，请在 **菜单管理** 中改为 `/...`，或依赖 `/portal/**` 自动重定向。

## 客户项目用法

```bash
git checkout br_cms
git checkout -b client-xxx-website
# 修改站点设置、替换 portal 模板样式，或删除 portal 改用 Next.js + API
```

## 代码位置

- 领域层：`com.appsbj.sigan.cms.*`（entity / repository / service）
- 门户路径：`com.appsbj.sigan.cms.config.PortalPathProperties`
- CMS 菜单权限：`com.appsbj.sigan.cms.config.CmsMenuPermissionContributor`（从 `PermissionConfig` 自动发现 `cms-*` 资源，无需改 lib）
- 操作日志排除路径：`PortalInterceptorExcludePathContributor` + `app.portal.operation-log-exclude-patterns`（可选）
- 后台控制器：`controller.admin.cms`
- 前台控制器：`controller.portal`
- 模板：`templates/portal/**`、`templates/admin/cms/**`
