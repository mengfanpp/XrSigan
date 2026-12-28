-- ============================================
-- 流程管理模块数据库脚本（MySQL）
-- ============================================
-- 仅在 app.workflow.enabled=true 时需要执行。
-- 前置条件：已执行 init_starter.sql（用户、角色等基础表）。
-- 用法：mysql -u xrsigan -p xrsigan < docs/db/mysql/init_workflow.sql
-- ============================================

-- ============================================
-- 1. 审批流程业务表
-- ============================================

CREATE TABLE approval_processes (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    process_key VARCHAR(100) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_by CHAR(36),
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批流程定义';

CREATE TABLE approval_nodes (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    process_id CHAR(36) NOT NULL,
    node_name VARCHAR(100) NOT NULL,
    node_order INT NOT NULL,
    approver_type VARCHAR(20) NOT NULL,
    approver_id CHAR(36),
    is_required TINYINT(1) NOT NULL DEFAULT 1,
    node_type VARCHAR(20) NOT NULL DEFAULT 'APPROVAL',
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- approver_id 按 approver_type 可能指向用户/角色/组织，勿建 users 外键
    CONSTRAINT fk_approval_nodes_process FOREIGN KEY (process_id) REFERENCES approval_processes (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批节点';

CREATE TABLE approval_records (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    business_type VARCHAR(50) NOT NULL,
    business_id CHAR(36) NOT NULL,
    node_id CHAR(36),
    approver_id CHAR(36),
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    comment VARCHAR(1000),
    approved_at DATETIME,
    process_instance_id VARCHAR(64),
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_approval_records_node FOREIGN KEY (node_id) REFERENCES approval_nodes (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批记录';

-- ============================================
-- 2. 索引
-- ============================================

CREATE INDEX idx_approval_processes_process_key ON approval_processes (process_key);
CREATE INDEX idx_approval_processes_status ON approval_processes (status);
CREATE INDEX idx_approval_processes_key_active_status ON approval_processes (process_key, is_active, status);

CREATE INDEX idx_approval_nodes_process_id ON approval_nodes (process_id);
CREATE INDEX idx_approval_nodes_approver_id ON approval_nodes (approver_id);
CREATE INDEX idx_approval_nodes_status ON approval_nodes (status);
CREATE INDEX idx_approval_nodes_approver_type ON approval_nodes (approver_type);
CREATE INDEX idx_approval_nodes_process_order ON approval_nodes (process_id, node_order);

CREATE INDEX idx_approval_records_business ON approval_records (business_type, business_id);
CREATE INDEX idx_approval_records_business_id ON approval_records (business_id);
CREATE INDEX idx_approval_records_approver_id ON approval_records (approver_id);
CREATE INDEX idx_approval_records_node_id ON approval_records (node_id);
CREATE INDEX idx_approval_records_status ON approval_records (status);
CREATE INDEX idx_approval_records_approval_status ON approval_records (approval_status);
CREATE INDEX idx_approval_records_process_instance_id ON approval_records (process_instance_id);
CREATE INDEX idx_approval_records_business_status ON approval_records (business_type, business_id, status);
CREATE INDEX idx_approval_records_approver_status ON approval_records (approver_id, status);

-- ============================================
-- 3. 触发器：自动更新 updated_at
-- ============================================

DELIMITER $$

CREATE TRIGGER trg_approval_records_updated_at BEFORE UPDATE ON approval_records
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_approval_processes_updated_at BEFORE UPDATE ON approval_processes
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

CREATE TRIGGER trg_approval_nodes_updated_at BEFORE UPDATE ON approval_nodes
FOR EACH ROW BEGIN
    SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$

DELIMITER ;

-- Flowable 引擎表（ACT_*）由应用在 app.workflow.enabled=true 时自动创建，无需在此脚本中定义。
