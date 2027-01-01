-- ============================================
-- XrSigan 数据库初始化脚本（MySQL 8.0+）
-- 版本: 1.0.2
-- 说明: 通用 Web 项目启动模板数据库结构，包含用户权限、工作流、系统管理模块
-- ============================================

-- ============================================
-- 0. 前置准备（在 MySQL 管理员账号下执行）
-- ============================================

-- 创建数据库用户（如果不存在）
-- CREATE USER IF NOT EXISTS 'xrsigan'@'%' IDENTIFIED BY 'xrsigan';

-- 创建数据库（如果不存在），并指定默认字符集
-- CREATE DATABASE IF NOT EXISTS xrsigan CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 授权
-- GRANT ALL PRIVILEGES ON xrsigan.* TO 'xrsigan'@'%';
-- FLUSH PRIVILEGES;

USE xrsigan;

-- ============================================
-- 1. 通用设置
-- ============================================
SET NAMES utf8mb4;
SET time_zone = '+08:00';

-- ============================================
-- 2. 用户权限管理模块
-- ============================================

CREATE TABLE users (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    real_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    gender TINYINT NULL COMMENT '性别：0女，1男',
    position VARCHAR(100),
    org_code VARCHAR(50),
    org_code_1 VARCHAR(50),
    org_code_2 VARCHAR(50),
    is_super_admin TINYINT(1) NOT NULL DEFAULT 0,
    password_changed_at DATETIME NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

CREATE TABLE roles (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    name VARCHAR(50) NOT NULL UNIQUE,
    code VARCHAR(50) UNIQUE,
    description VARCHAR(500),
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE permissions (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    resource VARCHAR(100) NOT NULL,
    action VARCHAR(50) NOT NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限表';

CREATE TABLE user_roles (
    user_id CHAR(36) NOT NULL,
    role_id CHAR(36) NOT NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户-角色关联表';

CREATE TABLE role_permissions (
    role_id CHAR(36) NOT NULL,
    permission_id CHAR(36) NOT NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色-权限关联表';

CREATE TABLE tags (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    tag_type VARCHAR(50) NOT NULL,
    parent_id CHAR(36),
    idx INT NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tags_parent FOREIGN KEY (parent_id) REFERENCES tags (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签表';

CREATE TABLE terms_rules (
    id CHAR(36) NOT NULL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(64) NOT NULL,
    content LONGTEXT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    status INT NOT NULL,
    UNIQUE KEY uk_terms_rules_slug (slug),
    KEY idx_terms_rules_sort (sort_order),
    KEY idx_terms_rules_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='条款与规则';

CREATE TABLE region (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    enabled INT NULL,
    created_at BIGINT NULL,
    updated_at BIGINT NULL,
    status INT NULL,
    UNIQUE KEY uk_region_code (code),
    KEY idx_region_code_prefix (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='行政区划（GB/T 2260）';

CREATE TABLE organizations (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    name VARCHAR(200) NOT NULL,
    org_code VARCHAR(50) UNIQUE,
    org_type VARCHAR(20) NOT NULL DEFAULT 'DEPARTMENT' COMMENT 'COMPANY(legacy)/HEADQUARTERS/BRANCH/DEPARTMENT/TEAM/OTHER',
    parent_id CHAR(36),
    manager VARCHAR(100),
    phone VARCHAR(20),
    email VARCHAR(100),
    address VARCHAR(500),
    sort_order INT DEFAULT 0,
    remarks TEXT,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_organizations_parent FOREIGN KEY (parent_id) REFERENCES organizations (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='组织机构表';

-- ============================================
-- 3. 工作流模块（可选）
-- ============================================
-- 流程管理默认关闭（app.workflow.enabled=false）。
-- 启用流程管理时请执行：docs/db/mysql/init_workflow.sql
-- 详见：docs/db/WORKFLOW_MODULE.md

-- ============================================
-- 4. 系统管理模块
-- ============================================

CREATE TABLE system_configs (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    config_key VARCHAR(100) NOT NULL UNIQUE,
    config_value TEXT,
    description TEXT,
    value_type ENUM('TEXT','NUMBER','BOOLEAN','JSON') NOT NULL DEFAULT 'TEXT',
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

CREATE TABLE operation_logs (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    user_id CHAR(36),
    operation VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id CHAR(36),
    details JSON,
    ip_address VARCHAR(45),
    user_agent TEXT,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_operation_logs_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志';

CREATE TABLE password_history (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    user_id CHAR(36) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_password_history_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='密码历史记录';

-- 5. 索引
-- ============================================

CREATE INDEX idx_users_username ON users (username);
CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_status ON users (status);
CREATE INDEX idx_users_org_code ON users (org_code);
CREATE INDEX idx_users_org_code_1 ON users (org_code_1);
CREATE INDEX idx_users_org_code_2 ON users (org_code_2);
CREATE INDEX idx_users_is_super_admin ON users (is_super_admin);
CREATE INDEX idx_users_status_org_code ON users (status, org_code);
CREATE INDEX idx_users_org_codes ON users (org_code, org_code_1, org_code_2);

CREATE INDEX idx_roles_status ON roles (status);
CREATE INDEX idx_roles_code ON roles (code);

CREATE INDEX idx_permissions_status ON permissions (status);
CREATE INDEX idx_permissions_resource ON permissions (resource);

CREATE INDEX idx_tags_tag_type ON tags (tag_type);
CREATE INDEX idx_tags_parent_id ON tags (parent_id);
CREATE INDEX idx_tags_status ON tags (status);
CREATE INDEX idx_tags_name ON tags (name);
CREATE INDEX idx_tags_tag_type_idx ON tags (tag_type, idx);

CREATE INDEX idx_organizations_parent_id ON organizations (parent_id);
CREATE INDEX idx_organizations_org_code ON organizations (org_code);
CREATE INDEX idx_organizations_org_type ON organizations (org_type);
CREATE INDEX idx_organizations_status ON organizations (status);
CREATE INDEX idx_organizations_status_org_type ON organizations (status, org_type);

CREATE INDEX idx_operation_logs_user_id ON operation_logs (user_id);
CREATE INDEX idx_operation_logs_created_at ON operation_logs (created_at);
CREATE INDEX idx_operation_logs_resource_type ON operation_logs (resource_type);
CREATE INDEX idx_operation_logs_resource_id ON operation_logs (resource_id);
CREATE INDEX idx_operation_logs_status ON operation_logs (status);
CREATE INDEX idx_operation_logs_resource_type_id ON operation_logs (resource_type, resource_id);
CREATE INDEX idx_operation_logs_user_created ON operation_logs (user_id, created_at);
CREATE INDEX idx_operation_logs_resource_status_created ON operation_logs (resource_type, status, created_at);

CREATE INDEX idx_user_roles_status ON user_roles (status);
CREATE INDEX idx_role_permissions_status ON role_permissions (status);

CREATE INDEX idx_system_configs_status ON system_configs (status);
CREATE INDEX idx_system_configs_config_key ON system_configs (config_key);
CREATE INDEX idx_system_configs_key_status ON system_configs (config_key, status);

CREATE INDEX idx_password_history_user_id ON password_history (user_id);
CREATE INDEX idx_password_history_user_created ON password_history (user_id, created_at);

-- 6. 触发器：自动更新 updated_at
-- ============================================


DELIMITER $$

CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON users
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_system_configs_updated_at BEFORE UPDATE ON system_configs
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_tags_updated_at BEFORE UPDATE ON tags
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_organizations_updated_at BEFORE UPDATE ON organizations
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_operation_logs_updated_at BEFORE UPDATE ON operation_logs
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_roles_updated_at BEFORE UPDATE ON roles
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_permissions_updated_at BEFORE UPDATE ON permissions
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_user_roles_updated_at BEFORE UPDATE ON user_roles
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_role_permissions_updated_at BEFORE UPDATE ON role_permissions
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_password_history_updated_at BEFORE UPDATE ON password_history
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

DELIMITER ;

-- ============================================
-- 7. 初始化数据
-- ============================================

INSERT INTO users (id, username, password, email, real_name, is_super_admin, status, created_at, updated_at)
SELECT UUID(), 'admin', '$2a$10$HauzZIxfaW3p3UGpA2YwpeDyc1FHn8TJV4ny2iXuLwFfnbTsihi2m', 'admin@example.com', '系统管理员', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
VALUES
    (UUID(), 'system.name', 'XrSigan', '系统名称', 'TEXT', 0, NOW(), NOW()),
    (UUID(), 'system.version', '', '系统版本，留空时跟随构建版本', 'TEXT', 0, NOW(), NOW()),
    (UUID(), 'approval.auto_assign', 'true', '是否自动分配审批人', 'BOOLEAN', 0, NOW(), NOW()),
    (UUID(), 'notification.email_enabled', 'true', '是否启用邮件通知', 'BOOLEAN', 0, NOW(), NOW()),
    (UUID(), 'notification.sms_enabled', 'false', '是否启用短信通知', 'BOOLEAN', 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    config_value = VALUES(config_value),
    description = VALUES(description),
    value_type = VALUES(value_type),
    status = VALUES(status),
    updated_at = NOW();

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'password.rule',
       '{"minLength":8,"maxLength":50,"requireDigit":true,"requireLowercase":true,"requireUppercase":true,"requireSpecialChar":true,"hint":"密码长度8-50位，必须包含数字、小写字母、大写字母和特殊字符","validationMessage":"密码不符合要求"}',
       '密码验证规则配置（JSON格式），包含长度与字符要求',
       'JSON', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'password.rule');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'password.expiration.days', '90', '密码过期时间（天数），0 表示永不过期', 'NUMBER', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'password.expiration.days');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'password.history.count', '3', '密码历史记录数量，最近 N 次不可重复', 'NUMBER', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'password.history.count');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'login.captcha.enabled', 'true', '登录验证码开关', 'BOOLEAN', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'login.captcha.enabled');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'login.single.session.enabled', 'false', '单设备登录限制开关', 'BOOLEAN', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'login.single.session.enabled');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'login.ratelimit.enabled', 'true', '登录限流总开关', 'BOOLEAN', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'login.ratelimit.enabled');

INSERT INTO system_configs (id, config_key, config_value, description, value_type, status, created_at, updated_at)
SELECT UUID(), 'login.ratelimit.config', '{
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
}', '登录限流详细配置（Web/API）', 'JSON', 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM system_configs WHERE config_key = 'login.ratelimit.config');

INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at)
SELECT UUID(), '科技', '科技类新闻', 'news', 0, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tags WHERE name = '科技' AND tag_type = 'news');

INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at)
SELECT UUID(), '财经', '财经类新闻', 'news', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tags WHERE name = '财经' AND tag_type = 'news');

INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at)
SELECT UUID(), '社会', '社会类新闻', 'news', 2, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tags WHERE name = '社会' AND tag_type = 'news');

INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at)
SELECT UUID(), '系统通知', '系统相关通知', 'notice', 0, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tags WHERE name = '系统通知' AND tag_type = 'notice');

INSERT INTO tags (id, name, description, tag_type, idx, status, created_at, updated_at)
SELECT UUID(), '公告通知', '公告类通知', 'notice', 1, 0, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tags WHERE name = '公告通知' AND tag_type = 'notice');

-- 条款与规则示例：使用条款、隐私政策、服务协议（可在管理后台修改正文）
INSERT INTO terms_rules (id, title, slug, content, sort_order, status, created_at, updated_at)
SELECT UUID(), '使用条款', 'terms-of-use', '<h2>使用条款</h2><p>欢迎使用本服务。使用本服务前，请仔细阅读本条款。</p><p>您继续使用本服务即表示您理解并同意本条款。</p><p><em>以下为占位示例，请在管理后台「条款与规则」中替换为正式发布文案。</em></p>', 0, 0, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM terms_rules WHERE title = '使用条款' AND status <> -1);

INSERT INTO terms_rules (id, title, slug, content, sort_order, status, created_at, updated_at)
SELECT UUID(), '隐私政策', 'privacy-policy', '<h2>隐私政策</h2><p>我们重视您的个人信息保护。本政策说明我们如何收集、使用与存储相关信息。</p><p><em>以下为占位示例，请在管理后台「条款与规则」中替换为正式发布文案。</em></p>', 1, 0, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM terms_rules WHERE title = '隐私政策' AND status <> -1);

INSERT INTO terms_rules (id, title, slug, content, sort_order, status, created_at, updated_at)
SELECT UUID(), '服务协议', 'service-agreement', '<h2>服务协议</h2><p>本协议约定您与本平台之间关于使用相关服务的内容与责任。</p><p><em>以下为占位示例，请在管理后台「条款与规则」中替换为正式发布文案。</em></p>', 2, 0, NOW(6), NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM terms_rules WHERE title = '服务协议' AND status <> -1);

INSERT INTO roles (id, name, code, description, status, created_at, updated_at)
VALUES
    (UUID(), '系统管理员', 'ADMIN', '系统管理员，拥有所有权限', 0, NOW(), NOW()),
    (UUID(), '部门经理', 'MANAGER', '部门经理，拥有部门管理权限', 0, NOW(), NOW()),
    (UUID(), '普通员工', 'EMPLOYEE', '普通员工，拥有基本操作权限', 0, NOW(), NOW()),
    (UUID(), '审批员', 'APPROVER', '审批员，拥有审批权限', 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    code = VALUES(code),
    description = VALUES(description),
    status = VALUES(status),
    updated_at = NOW();

INSERT INTO user_roles (user_id, role_id, status, created_at, updated_at)
SELECT u.id, r.id, 0, NOW(), NOW()
FROM users u
JOIN roles r ON r.code = 'ADMIN'
WHERE u.username = 'admin'
ON DUPLICATE KEY UPDATE updated_at = NOW();

UPDATE users SET password_changed_at = NOW()
WHERE password_changed_at IS NULL;

CREATE TABLE IF NOT EXISTS stored_files (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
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
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='上传文件台账';
