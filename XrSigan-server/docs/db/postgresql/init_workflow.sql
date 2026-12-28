-- ============================================
-- 流程管理模块数据库脚本（PostgreSQL）
-- ============================================
-- 仅在 app.workflow.enabled=true 时需要执行。
-- 前置条件：已执行 init_starter.sql（用户、角色等基础表）。
-- 用法：psql -U xrsigan -d xrsigan -f docs/db/postgresql/init_workflow.sql
-- ============================================

-- ============================================
-- 1. 审批流程业务表
-- ============================================

CREATE TABLE approval_processes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    process_key VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_by UUID REFERENCES users(id),
    status INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE approval_nodes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    process_id UUID NOT NULL REFERENCES approval_processes(id) ON DELETE CASCADE,
    node_name VARCHAR(100) NOT NULL,
    node_order INTEGER NOT NULL,
    approver_type VARCHAR(20) NOT NULL,
    approver_id UUID,
    is_required BOOLEAN NOT NULL DEFAULT true,
    node_type VARCHAR(20) NOT NULL DEFAULT 'APPROVAL',
    status INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE approval_records (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    business_type VARCHAR(50) NOT NULL,
    business_id UUID NOT NULL,
    node_id UUID REFERENCES approval_nodes(id),
    approver_id UUID REFERENCES users(id),
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    comment VARCHAR(1000),
    approved_at TIMESTAMP,
    process_instance_id VARCHAR(64),
    status INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- 2. 索引
-- ============================================

CREATE INDEX idx_approval_processes_process_key ON approval_processes(process_key);
CREATE INDEX idx_approval_processes_status ON approval_processes(status);
CREATE INDEX idx_approval_processes_key_active_status ON approval_processes(process_key, is_active, status);

CREATE INDEX idx_approval_nodes_process_id ON approval_nodes(process_id);
CREATE INDEX idx_approval_nodes_approver_id ON approval_nodes(approver_id);
CREATE INDEX idx_approval_nodes_status ON approval_nodes(status);
CREATE INDEX idx_approval_nodes_approver_type ON approval_nodes(approver_type);
CREATE INDEX idx_approval_nodes_process_order ON approval_nodes(process_id, node_order);

CREATE INDEX idx_approval_records_business ON approval_records(business_type, business_id);
CREATE INDEX idx_approval_records_business_id ON approval_records(business_id);
CREATE INDEX idx_approval_records_approver_id ON approval_records(approver_id);
CREATE INDEX idx_approval_records_node_id ON approval_records(node_id);
CREATE INDEX idx_approval_records_status ON approval_records(status);
CREATE INDEX idx_approval_records_approval_status ON approval_records(approval_status);
CREATE INDEX idx_approval_records_process_instance_id ON approval_records(process_instance_id);
CREATE INDEX idx_approval_records_business_status ON approval_records(business_type, business_id, status);
CREATE INDEX idx_approval_records_approver_status ON approval_records(approver_id, status);

-- ============================================
-- 3. 触发器：自动更新 updated_at
-- ============================================

CREATE TRIGGER update_approval_records_updated_at BEFORE UPDATE ON approval_records FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER update_approval_processes_updated_at BEFORE UPDATE ON approval_processes FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER update_approval_nodes_updated_at BEFORE UPDATE ON approval_nodes FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- Flowable 引擎表（ACT_*）由应用在 app.workflow.enabled=true 时自动创建，无需在此脚本中定义。
