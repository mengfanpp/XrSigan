package com.appsbj.starter.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * 管理端 AI 对话请求（spike）。
 */
public class AdminAiChatRequest {

    @NotBlank(message = "消息不能为空")
    @Size(max = 4000, message = "消息最长 4000 字符")
    private String message;

    /** 已有会话；空则按当前用户新建一段。 */
    private UUID conversationId;

    /** 可选：限定检索的知识库 */
    private UUID libraryId;

    /** 可选：按标签过滤（任一命中） */
    private List<String> tags;

    /** 可选：assistant | ops-readonly；空则沿用会话或配置默认 */
    private String agentProfile;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public void setConversationId(UUID conversationId) {
        this.conversationId = conversationId;
    }

    public UUID getLibraryId() {
        return libraryId;
    }

    public void setLibraryId(UUID libraryId) {
        this.libraryId = libraryId;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getAgentProfile() {
        return agentProfile;
    }

    public void setAgentProfile(String agentProfile) {
        this.agentProfile = agentProfile;
    }
}
