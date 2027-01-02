# 数据库脚本

MySQL 与 PostgreSQL 各有一套初始化脚本。表结构变更后同步更新 [SCHEMA.md](SCHEMA.md)。`.sql` 不会进入 AI 知识库。

```
docs/db/
├── mysql/           init_*.sql 与 drop_*_tables.sql
├── postgresql/      同上
├── SCHEMA.md        数据字典
└── README.md
```

## 初始化

| 脚本 | 何时执行 |
|------|----------|
| `init_sigan.sql` | 基础库，必须 |
| `init_cms.sql` | 启用 CMS |
| `init_workflow.sql` | 启用工作流。Flowable 的 `ACT_*` 表由引擎在首次启动时创建 |
| `init_ai.sql` | 启用 AI 助手 |

```bash
# PostgreSQL
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_sigan.sql

# MySQL
mysql -u xrsigan -p xrsigan < docs/db/mysql/init_sigan.sql
```

Docker Compose 使用 PostgreSQL，空库启动时会自动执行基础脚本和已开启模块的脚本。

关闭可选模块并清表时，执行对应的 `drop_cms_tables.sql`、`drop_workflow_tables.sql` 或 `drop_ai_tables.sql`。

## Profile

- 本地默认：`dev,mysql`
- PostgreSQL：`SPRING_PROFILES_ACTIVE=dev,postgresql`
- 生产：`prod,mysql` 或 `prod,postgresql`

数据源配置在 `src/main/resources/db/mysql/application-mysql.yml` 和 `src/main/resources/db/postgresql/application-postgresql.yml`。

CMS、工作流、AI 的启用步骤分别见 [CMS](../features/CMS.md)、[工作流](../features/工作流.md) 和 [AI 助手](../development/SPRING_AI_AGENT.md)。
