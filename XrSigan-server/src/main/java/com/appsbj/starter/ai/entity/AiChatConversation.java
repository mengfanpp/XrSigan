package com.appsbj.starter.ai.entity;

import com.appsbj.starter.base.entity.BaseObj;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "ai_chat_conversations")
public class AiChatConversation extends BaseObj {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(nullable = false, length = 200)
    private String title;

    /** assistant | ops-readonly */
    @Column(name = "agent_profile", length = 32)
    private String agentProfile;

    /** 超出窗口的较早轮次摘要，供后续提问注入提示词 */
    @Lob
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "context_summary")
    private String contextSummary;

    /** 摘要已覆盖的消息条数（从会话开头计） */
    @Column(name = "summary_covered_count")
    private Integer summaryCoveredCount;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAgentProfile() {
        return agentProfile;
    }

    public void setAgentProfile(String agentProfile) {
        this.agentProfile = agentProfile;
    }

    public String getContextSummary() {
        return contextSummary;
    }

    public void setContextSummary(String contextSummary) {
        this.contextSummary = contextSummary;
    }

    public Integer getSummaryCoveredCount() {
        return summaryCoveredCount;
    }

    public void setSummaryCoveredCount(Integer summaryCoveredCount) {
        this.summaryCoveredCount = summaryCoveredCount;
    }

    public int resolvedSummaryCoveredCount() {
        return summaryCoveredCount != null && summaryCoveredCount > 0 ? summaryCoveredCount : 0;
    }
}
