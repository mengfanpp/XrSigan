# 数据库索引优化说明

## 📋 概述

本文档说明数据库索引的优化策略和新增索引的使用场景。

---

## 📁 文件说明

### 1. `init_starter.sql`
**位置**: PostgreSQL → `docs/db/postgresql/init_starter.sql`；MySQL → `docs/db/mysql/init_starter.sql`

**说明**: 数据库初始化脚本，包含基础索引，已为两种数据库各维护一套脚本

**基础索引**:
- 单列索引：用于常用查询字段
- 唯一索引：用于唯一性约束（username, email等）

### 2. `indexes_optimization.sql`
**位置**: `docs/db/indexes_optimization.sql`

**说明**: 索引优化脚本，包含复合索引和性能优化索引

**优化索引**:
- 复合索引：用于多字段组合查询
- 覆盖索引：优化特定查询场景

---

## 🔍 索引优化详情

### 1. 用户表 (users)

#### 基础索引（init_starter.sql）
- `idx_users_username` - 用户名索引（唯一）
- `idx_users_email` - 邮箱索引（唯一）
- `idx_users_status` - 状态索引
- `idx_users_org_code` - 第三级组织编码索引 ⭐ **新增**
- `idx_users_org_code_1` - 第二级组织编码索引 ⭐ **新增**
- `idx_users_org_code_2` - 第一级组织编码索引 ⭐ **新增**

#### 优化索引（indexes_optimization.sql）
- `idx_users_is_super_admin` - 超级管理员索引 ⭐ **新增**
- `idx_users_status_org_code` - 状态+组织编码复合索引 ⭐ **新增**

**查询场景**:
- `findByKeywordAndOrgCode` - 使用 `idx_users_status_org_code`
- `findByKeywordAndOrgCodeAndStatus` - 使用 `idx_users_status_org_code`
- `isSuperAdmin()` - 使用 `idx_users_is_super_admin`

---

### 2. 组织机构表 (organizations)

#### 基础索引（init_starter.sql）
- `idx_organizations_parent_id` - 父组织索引
- `idx_organizations_org_code` - 组织编码索引（唯一）
- `idx_organizations_org_type` - 组织类型索引 ⭐ **新增**
- `idx_organizations_status` - 状态索引

#### 优化索引（indexes_optimization.sql）
- `idx_organizations_status_org_type` - 状态+类型复合索引 ⭐ **新增**

**查询场景**:
- `findByKeywordAndOrgType` - 使用 `idx_organizations_status_org_type`

---

### 3. 审批记录表 (approval_records)

#### 基础索引（init_starter.sql）
- `idx_approval_records_business` - 业务类型+业务ID复合索引
- `idx_approval_records_business_id` - 业务ID索引 ⭐ **新增**
- `idx_approval_records_approver_id` - 审批人ID索引
- `idx_approval_records_node_id` - 节点ID索引 ⭐ **新增**
- `idx_approval_records_status` - 状态索引
- `idx_approval_records_approval_status` - 审批状态索引
- `idx_approval_records_process_instance_id` - 流程实例ID索引

#### 优化索引（indexes_optimization.sql）
- `idx_approval_records_business_status` - 业务类型+业务ID+状态复合索引 ⭐ **新增**
- `idx_approval_records_approver_status` - 审批人+状态复合索引 ⭐ **新增**

**查询场景**:
- `findByBusinessTypeAndBusinessId` - 使用 `idx_approval_records_business_status`
- `findByApproverId` - 使用 `idx_approval_records_approver_status`

---

### 4. 审批节点表 (approval_nodes)

#### 基础索引（init_starter.sql）
- `idx_approval_nodes_process_id` - 流程ID索引
- `idx_approval_nodes_approver_id` - 审批人ID索引 ⭐ **新增**
- `idx_approval_nodes_status` - 状态索引

#### 优化索引（indexes_optimization.sql）
- `idx_approval_nodes_approver_type` - 审批人类型索引 ⭐ **新增**
- `idx_approval_nodes_process_order` - 流程ID+节点顺序复合索引 ⭐ **新增**

**查询场景**:
- 按审批人类型筛选节点 - 使用 `idx_approval_nodes_approver_type`
- 按流程和顺序查询节点 - 使用 `idx_approval_nodes_process_order`

---

### 5. 操作日志表 (operation_logs)

#### 基础索引（init_starter.sql）
- `idx_operation_logs_user_id` - 用户ID索引
- `idx_operation_logs_created_at` - 创建时间索引
- `idx_operation_logs_resource_type` - 资源类型索引
- `idx_operation_logs_resource_id` - 资源ID索引 ⭐ **新增**
- `idx_operation_logs_status` - 状态索引

#### 优化索引（indexes_optimization.sql）
- `idx_operation_logs_resource_type_id` - 资源类型+资源ID复合索引 ⭐ **新增**
- `idx_operation_logs_user_created` - 用户ID+创建时间复合索引 ⭐ **新增**
- `idx_operation_logs_resource_status_created` - 资源类型+状态+创建时间复合索引 ⭐ **新增**

**查询场景**:
- `findByResourceId` - 使用 `idx_operation_logs_resource_id`
- `findByUserIdAndTimeRange` - 使用 `idx_operation_logs_user_created`
- `findByResourceTypeAndCreatedAtBetweenAndStatusNot` - 使用 `idx_operation_logs_resource_status_created`

---

### 6. 标签表 (tags)

#### 基础索引（init_starter.sql）
- `idx_tags_tag_type` - 标签类型索引
- `idx_tags_parent_id` - 父标签ID索引
- `idx_tags_status` - 状态索引
- `idx_tags_name` - 标签名称索引
- `idx_tags_tag_type_idx` - 标签类型+排序索引复合索引

#### 优化索引（indexes_optimization.sql）
- `idx_tags_tag_type_status` - 标签类型+状态复合索引 ⭐ **新增**
- `idx_tags_parent_status` - 父标签ID+状态复合索引 ⭐ **新增**

**查询场景**:
- `findByTagType` - 使用 `idx_tags_tag_type_status`
- `findByTagTypeAndParent` - 使用 `idx_tags_parent_status`

---

### 7. 审批流程表 (approval_processes)

#### 基础索引（init_starter.sql）
- `idx_approval_processes_process_key` - 流程标识索引
- `idx_approval_processes_status` - 状态索引

#### 优化索引（indexes_optimization.sql）
- `idx_approval_processes_key_active_status` - 流程标识+是否激活+状态复合索引 ⭐ **新增**

**查询场景**:
- `findByProcessKeyAndIsActive` - 使用 `idx_approval_processes_key_active_status`
- `findActiveProcesses` - 使用 `idx_approval_processes_key_active_status`

---

### 8. 系统配置表 (system_configs)

#### 基础索引（init_starter.sql）
- `idx_system_configs_config_key` - 配置键索引（唯一）
- `idx_system_configs_status` - 状态索引

#### 优化索引（indexes_optimization.sql）
- `idx_system_configs_key_status` - 配置键+状态复合索引 ⭐ **新增**

**查询场景**:
- `findByConfigKey` - 使用 `idx_system_configs_key_status`
- `findActive` - 使用 `idx_system_configs_key_status`

---

## 📊 索引统计

### 新增基础索引（init_starter.sql）
- `idx_users_org_code` - 用户第三级组织索引
- `idx_users_org_code_1` - 用户第二级组织索引
- `idx_users_org_code_2` - 用户第一级组织索引
- `idx_organizations_org_type` - 组织机构类型索引
- `idx_approval_records_business_id` - 审批记录业务ID索引
- `idx_approval_records_node_id` - 审批记录节点ID索引
- `idx_approval_nodes_approver_id` - 审批节点审批人ID索引
- `idx_operation_logs_resource_id` - 操作日志资源ID索引

**总计**: 8个基础索引

### 新增优化索引（indexes_optimization.sql）
- `idx_users_is_super_admin` - 用户超级管理员索引
- `idx_users_status_org_code` - 用户状态+组织编码复合索引
- `idx_organizations_status_org_type` - 组织机构状态+类型复合索引
- `idx_approval_records_business_status` - 审批记录业务+状态复合索引
- `idx_approval_records_approver_status` - 审批记录审批人+状态复合索引
- `idx_approval_nodes_approver_type` - 审批节点审批人类型索引
- `idx_approval_nodes_process_order` - 审批节点流程+顺序复合索引
- `idx_operation_logs_resource_type_id` - 操作日志资源类型+ID复合索引
- `idx_operation_logs_user_created` - 操作日志用户+时间复合索引
- `idx_operation_logs_resource_status_created` - 操作日志资源+状态+时间复合索引
- `idx_tags_tag_type_status` - 标签类型+状态复合索引
- `idx_tags_parent_status` - 标签父标签+状态复合索引
- `idx_approval_processes_key_active_status` - 审批流程标识+激活+状态复合索引
- `idx_system_configs_key_status` - 系统配置键+状态复合索引

**总计**: 14个优化索引

---

## 🚀 使用方法

### 1. 新项目初始化

```bash
# 1. 执行基础初始化脚本（包含基础索引）
psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_starter.sql
# 如果需要 MySQL 支持，请执行 docs/db/mysql/init_starter.sql

# 2. 执行索引优化脚本（添加优化索引）
psql -U xrsigan -d xrsigan -f docs/db/indexes_optimization.sql
```

### 2. 现有项目升级

```bash
# 仅执行索引优化脚本（基础索引已在 init_starter.sql 中）
psql -U xrsigan -d xrsigan -f docs/db/indexes_optimization.sql
```

---

## ⚠️ 注意事项

1. **索引维护成本**: 索引会占用存储空间，并影响写入性能
2. **选择性**: 索引对高选择性字段（如唯一字段）效果最好
3. **查询频率**: 只为频繁查询的字段创建索引
4. **复合索引顺序**: 复合索引的字段顺序很重要，应按照查询频率和选择性排序
5. **监控**: 定期监控索引使用情况，删除未使用的索引

---

## 📈 性能提升预期

### 查询性能提升
- **单字段查询**: 提升 10-100倍（取决于数据量）
- **复合查询**: 提升 5-50倍（取决于索引覆盖度）
- **排序查询**: 提升 2-10倍（使用索引排序）

### 典型场景
- 用户按部门查询：**提升 50-100倍**
- 操作日志按资源查询：**提升 20-50倍**
- 审批记录按业务查询：**提升 30-80倍**

---

## 🔍 索引使用验证

### 查看索引使用情况（PostgreSQL）

```sql
-- 查看表的所有索引
SELECT indexname, indexdef 
FROM pg_indexes 
WHERE tablename = 'users';

-- 查看索引使用统计
SELECT 
    schemaname,
    tablename,
    indexname,
    idx_scan as index_scans,
    idx_tup_read as tuples_read,
    idx_tup_fetch as tuples_fetched
FROM pg_stat_user_indexes
WHERE tablename = 'users'
ORDER BY idx_scan DESC;
```

---

## 📝 索引维护建议

1. **定期分析**: 使用 `ANALYZE` 命令更新统计信息
2. **重建索引**: 定期重建索引以优化性能
3. **监控大小**: 监控索引大小，避免过度占用空间
4. **删除未使用**: 删除长时间未使用的索引

```sql
-- 更新统计信息
ANALYZE users;

-- 重建索引
REINDEX INDEX idx_users_status_org_code;

-- 查看索引大小
SELECT 
    schemaname,
    tablename,
    indexname,
    pg_size_pretty(pg_relation_size(indexrelid)) AS index_size
FROM pg_stat_user_indexes
ORDER BY pg_relation_size(indexrelid) DESC;
```

---

**索引优化完成！** 🎉

