# XrSigan 数据字典（SCHEMA）

本文供管理端 AI 助手检索。描述表用途、关键字段和关联，**不是**实时行数据。  
实时数量、开关状态走只读 Tool，不要用本文猜测当前库里有多少用户。

通用约定：

- 多数业务表主键为 UUID（MySQL 存 `CHAR(36)`；PostgreSQL 中 `terms_rules`、`stored_files`、CMS 和 AI 表也存 `CHAR(36)`）
- `status`：`0` 启用，`-1` 删除；部分表另有禁用态
- 时间字段一般为 `created_at` / `updated_at`
- 密码、API Key、哈希只存在库中，助手不得展示明文

权威 DDL：`docs/db/mysql/`、`docs/db/postgresql/`。表结构变更后请重建知识库索引。

## 用户与权限

### users（系统用户）

登录账号与人员档案。当前字段：`id`、`username`、`password`（哈希，禁止复述）、`email`、`real_name`、`phone`、`gender`（0 女 / 1 男）、`position`、`org_code`、`org_code_1`、`org_code_2`、`is_super_admin`、`password_changed_at`、`status`、`created_at`、`updated_at`。  
以本字典和现行 DDL（`init_sigan.sql`）为准；历史分析文档若未写 `gender`，不代表当前表没有该字段。  
关联：`user_roles.user_id` → `users.id`；`organizations` 通过 `org_code` 关联。

### roles / permissions / user_roles / role_permissions

RBAC：用户拥有角色，角色拥有权限。  
`permissions.resource` + `permissions.action` 组成如 `users.list`、`ai.chat`。  
`roles.code` 如 `ADMIN`。

### organizations（组织机构）

树形组织。关键字段：`name`、`org_code`、`org_type`（HEADQUARTERS / BRANCH / DEPARTMENT / TEAM / OTHER）、`parent_id`。

### tags / terms_rules / region

- `tags`：分类标签，可有 `parent_id`
- `terms_rules`：条款与规则，`title` + `content`
- `region`：行政区划，`code` 为 GB/T 2260

## 系统管理

### system_configs（系统配置）

`config_key` 唯一，`config_value` 为文本，`value_type` 为 TEXT / NUMBER / BOOLEAN / JSON。  
AI 供应商配置键为 `ai.provider`（JSON，含密钥，助手只能看脱敏摘要）。

### operation_logs（操作日志）

审计：`user_id`、`operation`、`resource_type`、`resource_id`、`details`、`ip_address`。  
AI 调用只读工具时会写 `operation` 如 `AI调用工具：查询用户数量`，`resource_type=ai`。

### password_history

用户历史密码哈希，用于禁止重复使用近期密码。不含可还原明文。

## AI 助手

### ai_chat_conversations / ai_chat_messages

按登录用户保存会话。会话有 `username`、`title`、`agent_profile`（`assistant` / `ops-readonly`）、较早轮次摘要 `context_summary`、摘要覆盖条数 `summary_covered_count`。  
消息有 `role`（user / assistant）、`content`、RAG 引用 `sources_json`、Tool 轨迹 `tools_json`。

### ai_knowledge_libraries / ai_knowledge_files

知识库分库与上传/抓取文件。库有 `code`、`name`、`extra_dirs`。  
文件有 `library_id`、`original_name`、`file_ext`、`tags`、`source_url`。  
向量不在业务库，而在本机 `~/.xrsigan/ai-vector-stores/`。

## 工作流（可选，`app.workflow.enabled`）

### approval_processes / approval_nodes / approval_records

- 流程定义：`name`、`process_key`、`is_active`
- 节点：`process_id`、`node_order`、`approver_type`、`approver_id`
- 审批记录：`business_type`、`business_id`、`approval_status`（如 PENDING）、`process_instance_id`

引擎表由 Flowable 自行管理，不在本字典展开。

## CMS / 官网（可选，`app.cms.enabled`）

| 表 | 用途 | 关键字段 |
|----|------|----------|
| `cms_menus` / `cms_menu_items` | 站点菜单树 | `code`、`title`、`url`、`parent_id` |
| `cms_pages` | 单页 | `slug`、`title`、`content`、SEO 字段 |
| `cms_articles` | 文章 | `slug`、`title`、`category`、`published_at` |
| `cms_banners` | 横幅 | `image_url`、`position` |
| `cms_faqs` | 常见问题 | `question`、`answer` |
| `cms_links` | 友情链接 | `name`、`url` |
| `stored_files` | 上传台账 | `original_name`、`public_url`、`storage_type`、`biz_module` |

## 常见问法

### 用户、角色、权限怎么关联？

`users` 与 `roles` 是多对多，中间表 `user_roles`（`user_id`、`role_id`）。  
`roles` 与 `permissions` 是多对多，中间表 `role_permissions`（`role_id`、`permission_id`）。  
`permissions` 使用 `resource` + `action`，例如 `users.list`、`ai.chat`，不要写成 `module` 或 `order:read`。

## 关系速查

```text
users ─┬─ user_roles ─ roles ─ role_permissions ─ permissions
       ├─ organizations（org_code）
       └─ operation_logs

ai_chat_conversations ─ ai_chat_messages
ai_knowledge_libraries ─ ai_knowledge_files

approval_processes ─ approval_nodes ─ approval_records
cms_menus ─ cms_menu_items
```
