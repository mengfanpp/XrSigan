-- 已有库升级：助手消息保存 Tool 轨迹，重开会话可回看
ALTER TABLE ai_chat_messages
    ADD COLUMN IF NOT EXISTS tools_json TEXT;
