-- ============================================
-- XrSigan 数据库初始化脚本
-- PostgreSQL 13+
-- 版本: 1.0.2
-- 说明: 通用Web项目启动模板数据库结构，包含用户权限、工作流、系统管理模块
-- 包含内容：
--   1. 用户权限管理模块（用户、角色、权限、组织机构）
--   2. 工作流模块（审批流程、审批节点、审批记录）
--   3. 系统管理模块（系统配置、操作日志、密码历史记录）
--   4. 密码管理功能（密码规则、密码过期、密码历史）
--   5. 验证码配置
--   6. 完整的索引优化
--   7. 初始角色和权限数据
-- ============================================

-- ============================================
-- 注意：以下数据库和用户创建操作需要在 PostgreSQL 超级用户权限下执行
-- 如果数据库和用户已存在，可以跳过这些步骤
-- ============================================

-- 创建数据库用户（如果不存在）
-- 注意：需要在 PostgreSQL 超级用户下执行，或使用已有用户
-- DO $$
-- BEGIN
--     IF NOT EXISTS (SELECT FROM pg_user WHERE usename = 'xrsigan') THEN
--         CREATE USER xrsigan WITH PASSWORD 'xrsigan';
--     END IF;
-- END
-- $$;

-- 创建数据库（如果不存在）
-- 注意：需要在 PostgreSQL 超级用户下执行
-- CREATE DATABASE xrsigan OWNER xrsigan;

-- 连接到数据库
-- \c xrsigan;

-- 授权
GRANT ALL PRIVILEGES ON SCHEMA public TO CURRENT_USER;

-- 创建扩展
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================
-- 1. 用户权限管理模块
-- ============================================

-- 用户表
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    real_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    gender INTEGER, -- 性别：0女，1男
    position VARCHAR(100),
    org_code VARCHAR(50), -- 第三级（最底层）部门编码
    org_code_1 VARCHAR(50), -- 第二级部门编码
    org_code_2 VARCHAR(50), -- 第一级（最顶层）部门编码
    is_super_admin INTEGER NOT NULL DEFAULT 0, -- 1=超级管理员，0=普通用户
    password_changed_at TIMESTAMP, -- 密码最后修改时间，用于判断密码是否过期
    status INTEGER NOT NULL DEFAULT 0, -- 0=启用，-10=禁用，-1=删除（逻辑删除）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 添加用户表字段注释
COMMENT ON COLUMN users.password_changed_at IS '密码最后修改时间，用于判断密码是否过期';
COMMENT ON COLUMN users.org_code IS '第三级（最底层）部门编码，关联组织机构表的org_code';
COMMENT ON COLUMN users.org_code_1 IS '第二级部门编码，关联组织机构表的org_code';
COMMENT ON COLUMN users.org_code_2 IS '第一级（最顶层）部门编码，关联组织机构表的org_code';

-- 角色表
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(50) UNIQUE NOT NULL,
    code VARCHAR(50) UNIQUE, -- 角色代码，用于权限控制
    description VARCHAR(500),
    status INTEGER NOT NULL DEFAULT 0, -- 0=启用，-10=禁用，-1=删除（逻辑删除）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 权限表
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(100) UNIQUE NOT NULL,
    description VARCHAR(500),
    resource VARCHAR(100) NOT NULL,
    action VARCHAR(50) NOT NULL,
    status INTEGER NOT NULL DEFAULT 0, -- 0=启用，-10=禁用，-1=删除（逻辑删除）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 用户角色关联表
CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    status INTEGER NOT NULL DEFAULT 0, -- 0=启用，-10=禁用，-1=删除（逻辑删除）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id)
);

-- 角色权限关联表
CREATE TABLE role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    status INTEGER NOT NULL DEFAULT 0, -- 0=启用，-10=禁用，-1=删除（逻辑删除）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (role_id, permission_id)
);

-- 标签表（通用标签/分类，通过 tag_type 区分不同模块）
CREATE TABLE tags (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    tag_type VARCHAR(50) NOT NULL, -- 标签类型，如：news（新闻）、notice（通知）、article（文章）等
    parent_id UUID REFERENCES tags(id),
    idx INTEGER NOT NULL DEFAULT 0, -- 排序索引，用于调整显示顺序
    status INTEGER NOT NULL DEFAULT 0, -- 0=启用，-10=禁用，-1=删除（逻辑删除）
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 条款与规则（服务协议、隐私政策、使用条款等）
CREATE TABLE terms_rules (
    id CHAR(36) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(64) NOT NULL UNIQUE,
    content TEXT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    status INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_terms_rules_sort ON terms_rules(sort_order);
CREATE INDEX idx_terms_rules_status ON terms_rules(status);

-- 行政区划（GB/T 2260 六位码；可导入民政部全量数据，以下为最小示例便于联调）
CREATE TABLE region (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    enabled INTEGER NULL,
    created_at BIGINT NULL,
    updated_at BIGINT NULL,
    status INTEGER NULL,
    CONSTRAINT uk_region_code UNIQUE (code)
);
CREATE INDEX idx_region_code_prefix ON region(code);

-- 组织机构表
CREATE TABLE organizations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(200) NOT NULL,
    org_code VARCHAR(50) UNIQUE,
    org_type VARCHAR(20) NOT NULL DEFAULT 'DEPARTMENT', -- COMPANY(legacy), HEADQUARTERS, BRANCH, DEPARTMENT, TEAM, OTHER
    parent_id UUID REFERENCES organizations(id),
    manager VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    address VARCHAR(500),
    sort_order INTEGER DEFAULT 0,
    remarks TEXT,
    status INTEGER NOT NULL DEFAULT 0, -- 0=正常，-1=删除
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- 2. 工作流模块（可选）
-- ============================================
-- 流程管理默认关闭（app.workflow.enabled=false）。
-- 启用流程管理时请执行：docs/db/postgresql/init_workflow.sql
-- 详见：docs/db/WORKFLOW_MODULE.md

-- ============================================
-- 3. 系统管理模块
-- ============================================

-- 系统配置表
CREATE TABLE system_configs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    config_key VARCHAR(100) UNIQUE NOT NULL,
    config_value TEXT,
    description TEXT,
    value_type VARCHAR(20) NOT NULL DEFAULT 'TEXT' CHECK (value_type IN ('TEXT','NUMBER','BOOLEAN','JSON')),
    status INTEGER NOT NULL DEFAULT 0, -- 0=正常，-1=删除
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 操作日志表
CREATE TABLE operation_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES users(id),
    operation VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID,
    details TEXT, -- JSON格式的详细信息
    ip_address VARCHAR(45),
    user_agent TEXT,
    status INTEGER NOT NULL DEFAULT 0, -- 0=正常，-1=删除
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 密码历史记录表
-- 用于记录用户修改密码的历史，防止使用最近N次修改过的密码
CREATE TABLE password_history (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    password_hash VARCHAR(255) NOT NULL,
    status INTEGER NOT NULL DEFAULT 0, -- 0=正常，-1=删除
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 添加密码历史记录表注释
COMMENT ON TABLE password_history IS '密码历史记录表，用于记录用户修改密码的历史';
COMMENT ON COLUMN password_history.user_id IS '用户ID';
COMMENT ON COLUMN password_history.password_hash IS '密码哈希值（BCrypt加密后的密码）';
COMMENT ON COLUMN password_history.created_at IS '创建时间（密码修改时间）';

-- ============================================
-- 4. 创建索引（提升查询性能）
-- ============================================

-- 用户表索引
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_users_org_code ON users(org_code);
CREATE INDEX idx_users_org_code_1 ON users(org_code_1);
CREATE INDEX idx_users_org_code_2 ON users(org_code_2);
CREATE INDEX idx_users_is_super_admin ON users(is_super_admin);
CREATE INDEX idx_users_status_org_code ON users(status, org_code);
CREATE INDEX idx_users_org_codes ON users(org_code, org_code_1, org_code_2);

-- 标签表索引
CREATE INDEX idx_tags_tag_type ON tags(tag_type);
CREATE INDEX idx_tags_parent_id ON tags(parent_id);
CREATE INDEX idx_tags_status ON tags(status);
CREATE INDEX idx_tags_name ON tags(name);
CREATE INDEX idx_tags_tag_type_idx ON tags(tag_type, idx);

-- 操作日志索引
CREATE INDEX idx_operation_logs_user_id ON operation_logs(user_id);
CREATE INDEX idx_operation_logs_created_at ON operation_logs(created_at);
CREATE INDEX idx_operation_logs_resource_type ON operation_logs(resource_type);
CREATE INDEX idx_operation_logs_resource_id ON operation_logs(resource_id);
CREATE INDEX idx_operation_logs_status ON operation_logs(status);

-- 组织机构索引
CREATE INDEX idx_organizations_parent_id ON organizations(parent_id);
CREATE INDEX idx_organizations_org_code ON organizations(org_code);
CREATE INDEX idx_organizations_org_type ON organizations(org_type);
CREATE INDEX idx_organizations_status ON organizations(status);

-- 角色表索引
CREATE INDEX idx_roles_status ON roles(status);
CREATE INDEX idx_roles_code ON roles(code);

-- 权限表索引
CREATE INDEX idx_permissions_status ON permissions(status);
CREATE INDEX idx_permissions_resource ON permissions(resource);

-- 用户角色关联表索引
CREATE INDEX idx_user_roles_status ON user_roles(status);

-- 角色权限关联表索引
CREATE INDEX idx_role_permissions_status ON role_permissions(status);

-- 系统配置索引
CREATE INDEX idx_system_configs_status ON system_configs(status);
CREATE INDEX idx_system_configs_config_key ON system_configs(config_key);
CREATE INDEX idx_system_configs_key_status ON system_configs(config_key, status);

-- 密码历史记录表索引
CREATE INDEX idx_password_history_user_id ON password_history(user_id);
CREATE INDEX idx_password_history_user_created ON password_history(user_id, created_at);

-- 组织机构表索引优化
CREATE INDEX idx_organizations_status_org_type ON organizations(status, org_type);

-- 操作日志表索引优化
CREATE INDEX idx_operation_logs_resource_type_id ON operation_logs(resource_type, resource_id);
CREATE INDEX idx_operation_logs_user_created ON operation_logs(user_id, created_at);
CREATE INDEX idx_operation_logs_resource_status_created ON operation_logs(resource_type, status, created_at);

-- 标签表索引优化
CREATE INDEX idx_tags_tag_type_status ON tags(tag_type, status);
CREATE INDEX idx_tags_parent_status ON tags(parent_id, status);

-- ============================================
-- 5. 创建触发器函数（自动更新updated_at字段）
-- ============================================

CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- 为相关表创建触发器
CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_system_configs_updated_at BEFORE UPDATE ON system_configs FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_tags_updated_at BEFORE UPDATE ON tags FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_organizations_updated_at BEFORE UPDATE ON organizations FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_operation_logs_updated_at BEFORE UPDATE ON operation_logs FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_roles_updated_at BEFORE UPDATE ON roles FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_permissions_updated_at BEFORE UPDATE ON permissions FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_user_roles_updated_at BEFORE UPDATE ON user_roles FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_role_permissions_updated_at BEFORE UPDATE ON role_permissions FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_password_history_updated_at BEFORE UPDATE ON password_history FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ============================================
-- 6. 授权
-- ============================================

-- 授权给当前用户（Docker 初始化时即为 POSTGRES_USER）
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO CURRENT_USER;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO CURRENT_USER;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO CURRENT_USER;

-- ============================================
-- 7. 插入初始数据
-- ============================================

-- 插入默认管理员用户（密码：admin）
-- 注意：密码使用BCrypt加密，"admin" 对应的加密值
-- 如果密码不匹配，请使用应用启动时的初始化逻辑或手动更新
INSERT INTO users (username, password, email, real_name, is_super_admin, status, created_at, updated_at)
VALUES (
    'admin',
    '$2a$10$HauzZIxfaW3p3UGpA2YwpeDyc1FHn8TJV4ny2iXuLwFfnbTsihi2m', -- BCrypt加密后的"aaaaaa"
    'admin@example.com',
    '系统管理员',
    1,
    0, -- status: 0=启用，-10=禁用，-1=删除
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (username) DO NOTHING;

-- 插入系统配置
INSERT INTO system_configs (config_key, config_value, description, value_type, status, created_at, updated_at) VALUES
('system.name', 'XrSigan', '系统名称', 'TEXT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('system.version', '', '系统版本，留空时跟随构建版本', 'TEXT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('approval.auto_assign', 'true', '是否自动分配审批人', 'BOOLEAN', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('notification.email_enabled', 'true', '是否启用邮件通知', 'BOOLEAN', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('notification.sms_enabled', 'false', '是否启用短信通知', 'BOOLEAN', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (config_key) DO UPDATE SET
    config_value = EXCLUDED.config_value,
    description = EXCLUDED.description,
    value_type = EXCLUDED.value_type,
    updated_at = CURRENT_TIMESTAMP;

-- 插入密码规则配置
INSERT INTO system_configs (config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT
    'password.rule',
    '{"minLength":8,"maxLength":50,"requireDigit":true,"requireLowercase":true,"requireUppercase":true,"requireSpecialChar":true,"hint":"密码长度8-50位，必须包含数字、小写字母、大写字母和特殊字符","validationMessage":"密码不符合要求"}',
    '密码验证规则配置（JSON格式），包含最小长度、最大长度、是否必须包含数字/字母/特殊字符等规则，以及提示信息',
    'JSON',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs WHERE config_key = 'password.rule'
);

-- 插入密码过期时间配置
INSERT INTO system_configs (config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT
    'password.expiration.days',
    '90',
    '密码过期时间（天数），0或null表示密码永不过期',
    'NUMBER',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs WHERE config_key = 'password.expiration.days'
);

-- 插入密码历史记录数量配置
INSERT INTO system_configs (config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT
    'password.history.count',
    '3',
    '密码历史记录数量，最近N次修改过的密码不能重复使用',
    'NUMBER',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs WHERE config_key = 'password.history.count'
);

-- 插入登录验证码开关配置
INSERT INTO system_configs (id, config_key, config_value, value_type, description, status, created_at, updated_at)
SELECT
    gen_random_uuid(),
    'login.captcha.enabled',
    'true',
    'BOOLEAN',
    '登录验证码开关：true-启用验证码，false-禁用验证码（默认：true）',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs
    WHERE config_key = 'login.captcha.enabled' AND status != -1
);

INSERT INTO system_configs (id, config_key, config_value, value_type, description, status, created_at, updated_at)
SELECT
    gen_random_uuid(),
    'login.single.session.enabled',
    'false',
    'BOOLEAN',
    '单设备登录限制开关',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs
    WHERE config_key = 'login.single.session.enabled' AND status != -1
);

INSERT INTO system_configs (id, config_key, config_value, value_type, description, status, created_at, updated_at)
SELECT
    gen_random_uuid(),
    'login.ratelimit.enabled',
    'true',
    'BOOLEAN',
    '登录限流总开关',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs
    WHERE config_key = 'login.ratelimit.enabled' AND status != -1
);

INSERT INTO system_configs (id, config_key, config_value, value_type, description, status, created_at, updated_at)
SELECT
    gen_random_uuid(),
    'login.ratelimit.config',
    '{
  "failOpen" : true,
  "web" : {
    "enabled" : true,
    "burst" : { "enabled" : true, "limit" : 2, "windowSeconds" : 2 },
    "sustained" : { "enabled" : true, "limit" : 10, "windowSeconds" : 60 },
    "blockSeconds" : 300,
    "maxFailedAttempts" : 5,
    "lockDurationSeconds" : 1800
  },
  "api" : {
    "enabled" : true,
    "burst" : { "enabled" : true, "limit" : 5, "windowSeconds" : 2 },
    "sustained" : { "enabled" : true, "limit" : 20, "windowSeconds" : 60 },
    "blockSeconds" : 300,
    "maxFailedAttempts" : 5,
    "lockDurationSeconds" : 1800
  }
}',
    'JSON',
    '登录限流详细配置（Web/API）',
    0,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM system_configs
    WHERE config_key = 'login.ratelimit.config' AND status != -1
);

-- 插入初始标签数据示例（可根据实际需求修改）
-- 新闻模块标签
INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at) VALUES
(uuid_generate_v4(), '科技', '科技类新闻', 'news', 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(uuid_generate_v4(), '财经', '财经类新闻', 'news', 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(uuid_generate_v4(), '社会', '社会类新闻', 'news', 2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

-- 通知模块标签
INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at) VALUES
(uuid_generate_v4(), '系统通知', '系统相关通知', 'notice', 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(uuid_generate_v4(), '公告通知', '公告类通知', 'notice', 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

-- 条款与规则示例：使用条款、隐私政策、服务协议（可在管理后台修改正文）
INSERT INTO terms_rules (id, title, slug, content, sort_order, status, created_at, updated_at)
SELECT uuid_generate_v4()::text, '使用条款', 'terms-of-use', $html$<h2>使用条款</h2><p>欢迎使用本服务。使用本服务前，请仔细阅读本条款。</p><p>您继续使用本服务即表示您理解并同意本条款。</p><p><em>以下为占位示例，请在管理后台「条款与规则」中替换为正式发布文案。</em></p>$html$, 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM terms_rules WHERE title = '使用条款' AND status <> -1);

INSERT INTO terms_rules (id, title, slug, content, sort_order, status, created_at, updated_at)
SELECT uuid_generate_v4()::text, '隐私政策', 'privacy-policy', $html$<h2>隐私政策</h2><p>我们重视您的个人信息保护。本政策说明我们如何收集、使用与存储相关信息。</p><p><em>以下为占位示例，请在管理后台「条款与规则」中替换为正式发布文案。</em></p>$html$, 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM terms_rules WHERE title = '隐私政策' AND status <> -1);

INSERT INTO terms_rules (id, title, slug, content, sort_order, status, created_at, updated_at)
SELECT uuid_generate_v4()::text, '服务协议', 'service-agreement', $html$<h2>服务协议</h2><p>本协议约定您与本平台之间关于使用相关服务的内容与责任。</p><p><em>以下为占位示例，请在管理后台「条款与规则」中替换为正式发布文案。</em></p>$html$, 2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM terms_rules WHERE title = '服务协议' AND status <> -1);

-- ============================================
-- 8. 插入初始角色和权限数据
-- ============================================

-- 插入基础角色数据
INSERT INTO roles (id, name, code, description, status, created_at) VALUES
(uuid_generate_v4(), '系统管理员', 'ADMIN', '系统管理员，拥有所有权限', 0, CURRENT_TIMESTAMP),
(uuid_generate_v4(), '部门经理', 'MANAGER', '部门经理，拥有部门管理权限', 0, CURRENT_TIMESTAMP),
(uuid_generate_v4(), '普通员工', 'EMPLOYEE', '普通员工，拥有基本操作权限', 0, CURRENT_TIMESTAMP),
(uuid_generate_v4(), '审批员', 'APPROVER', '审批员，拥有审批权限', 0, CURRENT_TIMESTAMP)
ON CONFLICT (name) DO UPDATE SET
    code = EXCLUDED.code,
    description = EXCLUDED.description,
    status = EXCLUDED.status,
    created_at = EXCLUDED.created_at;

-- 为admin用户分配管理员角色
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u, roles r
WHERE u.username = 'admin' AND r.code = 'ADMIN'
ON CONFLICT (user_id, role_id) DO NOTHING;

-- ============================================
-- 9. 为现有用户设置默认密码修改时间（如果字段已存在但值为空）
-- ============================================

UPDATE users
SET password_changed_at = CURRENT_TIMESTAMP
WHERE password_changed_at IS NULL;

CREATE TABLE IF NOT EXISTS stored_files (
    id CHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    original_name VARCHAR(255) NOT NULL,
    stored_path VARCHAR(500) NOT NULL,
    public_url VARCHAR(1000) NOT NULL,
    content_type VARCHAR(100),
    file_size BIGINT NOT NULL,
    category VARCHAR(20) NOT NULL DEFAULT 'other',
    storage_type VARCHAR(20) NOT NULL DEFAULT 'local',
    biz_module VARCHAR(50),
    uploaded_by VARCHAR(100),
    status INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
