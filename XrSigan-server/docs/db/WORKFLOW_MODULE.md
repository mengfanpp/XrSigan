# 流程管理模块（可选）

流程管理包含：审批流程配置（`approval_*` 表）、Flowable 工作流引擎（`ACT_*` 表）、待办任务与侧边栏「流程管理」菜单。

**默认关闭**（`app.workflow.enabled: false`）。不需要审批流程的业务系统无需任何额外配置。

## 启用步骤

### 1. 修改应用配置

在 `src/main/resources/application-common.yml`（或对应环境配置）中设置：

```yaml
app:
  workflow:
    enabled: true

spring:
  flowable:
    async-executor-activate: false
    history-level: full
```

说明：

- `app.workflow.enabled` 控制模块总开关（菜单、Controller、JPA 实体、Flowable 引擎）。
- Flowable 的 `enabled` 与 `database-schema-update` 会随 `app.workflow.enabled` 自动同步，无需手动设置。
- 开发环境（`dev` profile）下 JPA `ddl-auto: update` 可自动创建/更新 `approval_*` 表；生产环境建议使用下方 SQL 脚本。

### 2. 执行数据库脚本

在已执行 `init_sigan.sql` 的基础上，额外执行流程模块脚本：

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_workflow.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_workflow.sql
```

首次以 `app.workflow.enabled=true` 启动应用时，Flowable 会自动创建 `ACT_*` 引擎表（数量较多，属正常现象）。

### 3. 重启应用

重启后侧边栏将出现「流程管理」菜单，顶栏显示待办任务入口。系统启动时会自动初始化 `processes.*`、`tasks.*` 权限并分配给 ADMIN 角色。

## 关闭 / 清理

若曾启用过流程管理，现要永久关闭并清理数据库：

1. 设置 `app.workflow.enabled: false`（或删除该配置，默认为 false）。
2. 执行清理脚本：

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/drop_workflow_tables.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/drop_workflow_tables.sql
```

清理脚本会删除：

- 业务表：`approval_records`、`approval_nodes`、`approval_processes`
- Flowable 表：`ACT_*` / `act_*`、`FLW_*` 等（MySQL 上 Flowable 通常为大写表名）
- 权限数据：`processes`、`tasks` 相关 permissions 及 role_permissions 关联

若 MySQL 执行后仍有 `ACT_*` 残留，请使用最新版 `drop_workflow_tables.sql` 重新执行（已补全大写表名及遗漏表如 `ACT_EVT_LOG`、`ACT_RU_ACTINST` 等）。

## 相关文件

| 文件 | 说明 |
| --- | --- |
| `docs/db/mysql/init_workflow.sql` | MySQL 流程业务表初始化 |
| `docs/db/postgresql/init_workflow.sql` | PostgreSQL 流程业务表初始化 |
| `docs/db/mysql/drop_workflow_tables.sql` | MySQL 删除流程相关表 |
| `docs/db/postgresql/drop_workflow_tables.sql` | PostgreSQL 删除流程相关表 |
| `sigan-lib/sigan-workflow/` | 流程模块 Java 实现 |
