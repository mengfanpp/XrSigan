-- 已有库升级：会话保存较早轮次摘要，供多轮上下文管理
ALTER TABLE ai_chat_conversations
    ADD COLUMN IF NOT EXISTS context_summary TEXT;
ALTER TABLE ai_chat_conversations
    ADD COLUMN IF NOT EXISTS summary_covered_count INT NOT NULL DEFAULT 0;
