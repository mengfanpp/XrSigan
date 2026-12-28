-- 已有库升级：助手消息保存 Tool 轨迹，重开会话可回看
ALTER TABLE ai_chat_messages
    ADD COLUMN tools_json LONGTEXT NULL COMMENT '本轮 Tool 调用轨迹 JSON' AFTER sources_json;
