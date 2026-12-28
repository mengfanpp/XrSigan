-- ============================================
-- AI 助手会话（可选，app.ai.enabled=true 时使用）
-- 开发环境 ddl-auto=update 会自动建表；生产建议执行本脚本
-- ============================================

CREATE TABLE IF NOT EXISTS ai_chat_conversations (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    username VARCHAR(100) NOT NULL,
    title VARCHAR(200) NOT NULL,
    agent_profile VARCHAR(32) NULL,
    context_summary LONGTEXT NULL,
    summary_covered_count INT NOT NULL DEFAULT 0,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_chat_conv_user_updated (username, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 对话会话';

CREATE TABLE IF NOT EXISTS ai_chat_messages (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    conversation_id CHAR(36) NOT NULL,
    role VARCHAR(20) NOT NULL,
    content LONGTEXT NOT NULL,
    sources_json LONGTEXT NULL,
    tools_json LONGTEXT NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ai_chat_msg_conv FOREIGN KEY (conversation_id)
        REFERENCES ai_chat_conversations (id) ON DELETE CASCADE,
    INDEX idx_ai_chat_msg_conv_created (conversation_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 对话消息';

CREATE TABLE IF NOT EXISTS ai_knowledge_libraries (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    extra_dirs TEXT NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_ai_knowledge_libraries_code (code),
    INDEX idx_ai_knowledge_libraries_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 知识库（分库）';

CREATE TABLE IF NOT EXISTS ai_knowledge_files (
    id CHAR(36) PRIMARY KEY DEFAULT (UUID()),
    library_id CHAR(36) NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    file_ext VARCHAR(20) NULL,
    content_type VARCHAR(100) NULL,
    size_bytes BIGINT NOT NULL DEFAULT 0,
    uploaded_by VARCHAR(100) NULL,
    tags VARCHAR(500) NULL,
    source_url VARCHAR(1000) NULL,
    status INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_knowledge_files_created (created_at),
    INDEX idx_ai_knowledge_files_library (library_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 知识库上传文件';
