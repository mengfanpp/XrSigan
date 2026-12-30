-- ============================================
-- 删除 AI 助手会话表（可选清理）
-- ============================================

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS ai_knowledge_files;
DROP TABLE IF EXISTS ai_knowledge_libraries;
DROP TABLE IF EXISTS ai_chat_messages;
DROP TABLE IF EXISTS ai_chat_conversations;
SET FOREIGN_KEY_CHECKS = 1;
