-- ============================================
-- AI 助手会话（可选，app.ai.enabled=true 时使用）
-- 开发环境 ddl-auto=update 会自动建表；生产建议执行本脚本
-- ============================================
-- 实体把 UUID 按字符串存储，这里与之一致使用 CHAR(36)。

CREATE TABLE IF NOT EXISTS ai_chat_conversations (
    id CHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    username VARCHAR(100) NOT NULL,
    title VARCHAR(200) NOT NULL,
    agent_profile VARCHAR(32),
    context_summary TEXT,
    summary_covered_count INT DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_chat_conv_user_updated
    ON ai_chat_conversations (username, updated_at);

CREATE TABLE IF NOT EXISTS ai_chat_messages (
    id CHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    conversation_id CHAR(36) NOT NULL REFERENCES ai_chat_conversations(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    sources_json TEXT,
    tools_json TEXT,
    status INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_chat_msg_conv_created
    ON ai_chat_messages (conversation_id, created_at);

CREATE TABLE IF NOT EXISTS ai_knowledge_libraries (
    id CHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    extra_dirs TEXT,
    status INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_knowledge_libraries_created
    ON ai_knowledge_libraries (created_at);

CREATE TABLE IF NOT EXISTS ai_knowledge_files (
    id CHAR(36) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    library_id CHAR(36),
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    file_ext VARCHAR(20),
    content_type VARCHAR(100),
    size_bytes BIGINT NOT NULL DEFAULT 0,
    uploaded_by VARCHAR(100),
    tags VARCHAR(500),
    source_url VARCHAR(1000),
    status INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_knowledge_files_created
    ON ai_knowledge_files (created_at);

CREATE INDEX IF NOT EXISTS idx_ai_knowledge_files_library
    ON ai_knowledge_files (library_id);
