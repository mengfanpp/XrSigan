-- 已有库升级：会话记录所用 Agent Profile
ALTER TABLE ai_chat_conversations
    ADD COLUMN IF NOT EXISTS agent_profile VARCHAR(32);
