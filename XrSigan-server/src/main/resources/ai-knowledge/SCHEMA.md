# XrSigan 数据字典（SCHEMA）

本文供管理端 AI 助手检索。描述表用途、关键字段和关联，**不是**实时行数据。  
实时数量、开关状态走只读 Tool，不要用本文猜测当前库里有多少用户。

更完整说明见仓库 `docs/db/SCHEMA.md`。表结构变更后请重建知识库索引。`.sql` 脚本本身不会进入知识库。

通用约定：多数表主键为 UUID；`status=0` 启用、`-1` 删除；密码与 API Key 不得展示明文。

## 用户与权限

### users（系统用户）

字段：`id`、`username`、`password`（哈希，禁止复述）、`email`、`real_name`、`phone`、`gender`（0 女 / 1 男）、`position`、`org_code`、`org_code_1`、`org_code_2`、`is_super_admin`、`password_changed_at`、`status`、`created_at`、`updated_at`。

### roles（角色）

字段：`id`、`name`、`code`（如 ADMIN）、`description`、`status`、时间戳。

### permissions（权限）

字段：`id`、`name`、`description`、`resource`、`action`、`status`。`resource` + `action` 组成如 `users.list`、`ai.chat`。

### user_roles / role_permissions

- `user_roles`：`user_id` → `users.id`，`role_id` → `roles.id`
- `role_permissions`：`role_id` → `roles.id`，`permission_id` → `permissions.id`

用户通过角色获得权限。

### 用户、角色、权限怎么关联？

`users` ↔ `user_roles` ↔ `roles` ↔ `role_permissions` ↔ `permissions`。  
`permissions.resource` + `permissions.action` 组成权限码，例如 `users.list`、`ai.chat`。中间表字段是 `user_id` / `role_id` / `permission_id`。

### organizations（组织机构）

字段：`id`、`name`、`org_code`、`org_type`（HEADQUARTERS / BRANCH / DEPARTMENT / TEAM / OTHER）、`parent_id`、`manager`、`phone`、`email`、`address`、`sort_order`、`remarks`、`status`。用户表用 `org_code` 关联组织。

### tags / terms_rules / region / password_history

- `tags`：`name`、`tag_type`、`parent_id`
- `terms_rules`：`title`、`content`、`sort_order`
- `region`：行政区划，`code` 为 GB/T 2260
- `password_history`：用户历史密码哈希，禁止复述

## 系统管理

### system_configs

字段：`config_key`（唯一）、`config_value`、`description`、`value_type`（TEXT / NUMBER / BOOLEAN / JSON）、`status`。  
AI 供应商配置键为 `ai.provider`（JSON，含密钥，助手只能看脱敏摘要）。

### operation_logs

字段：`user_id`、`operation`、`resource_type`、`resource_id`、`details`、`ip_address`、`user_agent`。  
AI 调用只读工具时 `operation` 形如 `AI调用工具：查询用户数量`，`resource_type=ai`。

## AI 助手

| 表 | 用途 | 关键字段 |
|----|------|----------|
| `ai_chat_conversations` | 按用户保存会话 | `username`、`title`、`agent_profile`（assistant / ops-readonly）、`context_summary`、`summary_covered_count` |
| `ai_chat_messages` | 会话消息 | `conversation_id`、`role`、`content`、`sources_json`、`tools_json` |
| `ai_knowledge_libraries` | 知识库分库 | `code`、`name`、`extra_dirs` |
| `ai_knowledge_files` | 上传/抓取文件 | `library_id`、`original_name`、`file_ext`、`tags`、`source_url` |

向量文件在本机 `~/.xrsigan/ai-vector-stores/`，不在业务库。

## 可选模块

- 工作流（`app.workflow.enabled`）：`approval_processes`（`process_key`、`is_active`）、`approval_nodes`（`process_id`、`node_order`、`approver_type`）、`approval_records`（`business_type`、`business_id`、`approval_status`）
- CMS（`app.cms.enabled`）：`cms_menus`、`cms_menu_items`、`cms_pages`、`cms_articles`、`cms_banners`、`cms_faqs`、`cms_links`、`stored_files`

问「users 表有哪些字段」「权限怎么关联」时以本文为准；其他文档若列出旧字段清单，不得覆盖本文。  
问「现在有多少用户」时必须查实时 Tool。
