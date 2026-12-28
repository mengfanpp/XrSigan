-- 已有库升级：会话保存较早轮次摘要，供多轮上下文管理
ALTER TABLE ai_chat_conversations
    ADD COLUMN context_summary LONGTEXT NULL COMMENT '较早轮次摘要' AFTER agent_profile,
    ADD COLUMN summary_covered_count INT NOT NULL DEFAULT 0 COMMENT '摘要覆盖的消息条数' AFTER context_summary;
