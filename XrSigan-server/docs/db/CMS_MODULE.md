# CMS / 官网门户模块（可选）

CMS 包含：站点设置、菜单、单页、文章、Banner、FAQ、友情链接管理，以及官网门户前台页面。

**默认关闭**（`app.cms.enabled: false`）。不需要官网 CMS 的业务系统保持关闭即可，表现为纯管理后台。

## 启用步骤

### 1. 修改应用配置

在 `src/main/resources/application-common.yml`（或对应环境配置）中设置：

```yaml
app:
  cms:
    enabled: true
  portal:
    base-path: /          # 官网在根路径；改回 /portal 可恢复旧前缀
    serves-home: true     # / 由官网首页承接
  home:
    redirect: /console/    # serves-home=false 时，/ 重定向到此
```

说明：

- `app.cms.enabled` 控制模块总开关（菜单、Controller、JPA 实体、权限、门户公开路由）。
- CMS 关闭时会强制 `app.portal.serves-home=false`，保证 `/` 走管理端根重定向。
- 开发环境（`dev` profile）下 JPA `ddl-auto: update` 可自动创建/更新 `cms_*` 表；生产环境建议使用下方 SQL 脚本。

### 2. 执行数据库脚本

在已执行 `init_sigan.sql` 的基础上，额外执行 CMS 模块脚本：

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_cms.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_cms.sql
```

### 3. 重启应用

重启后侧边栏将出现「网站管理」菜单，根路径 `/` 为官网门户（当 `serves-home=true`）。系统启动时会自动初始化 `cms-*` 权限并分配给 ADMIN 角色；无数据时 `CmsSeedInitializer` 会写入示例内容。

## 关闭 / 清理

若曾启用过 CMS，现要永久关闭并清理数据库：

1. 设置 `app.cms.enabled: false`（或删除该配置，默认为 false）。
2. 执行清理脚本：

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/drop_cms_tables.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/drop_cms_tables.sql
```

## 相关文件

| 文件 | 说明 |
| --- | --- |
| `docs/db/mysql/init_cms.sql` | MySQL CMS 表与站点配置初始化 |
| `docs/db/postgresql/init_cms.sql` | PostgreSQL CMS 表与站点配置初始化 |
| `docs/db/mysql/drop_cms_tables.sql` | MySQL 删除 CMS 相关表 |
| `docs/db/postgresql/drop_cms_tables.sql` | PostgreSQL 删除 CMS 相关表 |
| `docs/features/CMS.md` | 功能说明与页面清单 |
| `src/main/java/com/appsbj/sigan/cms/` | CMS 模块 Java 实现 |
