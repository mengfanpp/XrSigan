# 数据库脚本使用说明

## 目录结构

```
docs/db/
├── mysql/
│   ├── init_sigan.sql            # 基础初始化
│   ├── init_cms.sql              # CMS 模块（可选）
│   ├── init_workflow.sql         # 流程管理模块（可选）
│   ├── init_ai.sql               # AI 助手模块（可选）
│   └── drop_*_tables.sql         # 删除对应可选模块的表
├── postgresql/
│   ├── init_sigan.sql            # 基础初始化
│   ├── init_cms.sql              # CMS 模块（可选）
│   ├── init_workflow.sql         # 流程管理模块（可选）
│   ├── init_ai.sql               # AI 助手模块（可选）
│   └── drop_*_tables.sql         # 删除对应可选模块的表
├── SCHEMA.md                     # 数据字典（供 AI 知识库检索：表/字段/关系）
├── WORKFLOW_MODULE.md            # 流程管理模块启用/关闭说明
├── INDEX_OPTIMIZATION.md         # 索引优化说明
├── MULTI_DATABASE_SUPPORT_PLAN.md# 多数据库规划
└── README.md                     # 本文档
```

表结构变更后请同步更新 `SCHEMA.md`，并在管理端重建知识库索引。`.sql` 脚本不会进入 RAG。

## 初始化脚本

| 数据库 | 脚本路径 | 说明 |
| --- | --- | --- |
| PostgreSQL | `docs/db/postgresql/init_sigan.sql` | 基础表、索引、触发器、初始数据（**不含**流程管理） |
| MySQL | `docs/db/mysql/init_sigan.sql` | 使用 `CHAR(36)` 存储 UUID，语法适配 MySQL 8.0+ |

### 流程管理（可选）

流程管理默认关闭。如需启用，请参阅 [WORKFLOW_MODULE.md](WORKFLOW_MODULE.md)，并额外执行 `init_workflow.sql`。

### CMS 与 AI 助手（可选）

启用时分别追加执行 `init_cms.sql` 和 `init_ai.sql`，CMS 详见 [CMS_MODULE.md](CMS_MODULE.md)。

Docker Compose 部署会在启动时自动执行基础脚本和已开启模块的脚本。

## 执行示例

```bash
# PostgreSQL 基础库
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_sigan.sql

# MySQL 基础库
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_sigan.sql

# 启用流程管理时追加（任选数据库）
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_workflow.sql
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_workflow.sql
```

## Profile 切换

1. 默认 Profile：`dev,mysql`
2. 切换 PostgreSQL：`SPRING_PROFILES_ACTIVE=dev,postgresql`
3. 生产环境：`SPRING_PROFILES_ACTIVE=prod,mysql` 或 `prod,postgresql`
4. 数据源配置位于：
   - PostgreSQL: `src/main/resources/db/postgresql/application-postgresql.yml`
   - MySQL: `src/main/resources/db/mysql/application-mysql.yml`

完成初始化后即可启动应用，两个数据库版本的基础数据结构保持完全一致。若仅更新索引，请参考 `docs/db/INDEX_OPTIMIZATION.md`。
