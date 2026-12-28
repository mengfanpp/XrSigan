package com.appsbj.starter.ai.service;

import com.appsbj.starter.ai.entity.AiChatMessage;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiChatPromptAssemblerTest {

    @Test
    void keepsToolAndSourceBriefsOnAssistantTurns() {
        AiChatMessage assistant = assistant("共有 3 个用户。",
                "[{\"name\":\"countUsers\",\"label\":\"查询用户数量\",\"status\":\"end\",\"summary\":\"总数 3\"}]",
                "[{\"title\":\"SCHEMA.md\"}]");
        String text = AiChatPromptAssembler.formatForPrompt(assistant);
        assertTrue(text.contains("共有 3 个用户。"));
        assertTrue(text.contains("[本轮工具]"));
        assertTrue(text.contains("查询用户数量：总数 3"));
        assertTrue(text.contains("[本轮引用]"));
        assertTrue(text.contains("SCHEMA.md"));
    }

    @Test
    void dropsOlderTurnsWhenOverMessageBudget() {
        List<AiChatMessage> stored = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            stored.add(user("问" + i));
            stored.add(assistant("答" + i, null, null));
        }
        AiChatPromptAssembler.Window window = AiChatPromptAssembler.window(stored, 6000, 4);
        assertEquals(8, window.older().size());
        assertEquals(4, window.recent().size());
        assertTrue(window.recent().get(0) instanceof UserMessage);
        assertEquals("问5", window.recent().get(0).getText());
        assertTrue(window.recent().get(3) instanceof AssistantMessage);
    }

    @Test
    void alignsWindowToStartWithUserTurn() {
        List<AiChatMessage> stored = List.of(
                user("先问表结构"),
                assistant("users 表有 id。", null, null),
                user("那角色呢"),
                assistant("通过 user_roles 关联。", null, null)
        );
        AiChatPromptAssembler.Window window = AiChatPromptAssembler.window(stored, 6000, 1);
        assertEquals(2, window.older().size());
        assertEquals(2, window.recent().size());
        assertTrue(window.recent().get(0) instanceof UserMessage);
        assertEquals("那角色呢", window.recent().get(0).getText());
        assertEquals("先问表结构", window.older().get(0).getContent());
    }

    @Test
    void queryRewriteSkipsFirstTurnAndUsesPreviousQuestion() {
        List<Message> firstTurn = List.of(new UserMessage("users 表有哪些字段？"));
        assertFalse(AiConversationQueryTransformer.hasPriorTurns(firstTurn));

        List<Message> followUp = List.of(
                new UserMessage("users 表有哪些字段？"),
                new AssistantMessage("users 含 id、username。"),
                new UserMessage("那它和角色怎么关联？")
        );
        assertTrue(AiConversationQueryTransformer.hasPriorTurns(followUp));
        assertEquals(
                "users 表有哪些字段？；那它和角色怎么关联？",
                AiConversationQueryTransformer.heuristicRewrite("那它和角色怎么关联？", followUp));
        assertEquals(
                "知识库现在要不要重建索引？",
                AiConversationQueryTransformer.heuristicRewrite("知识库现在要不要重建索引？", followUp));
    }

    private static AiChatMessage user(String content) {
        AiChatMessage message = new AiChatMessage();
        message.setRole(AiChatMessage.ROLE_USER);
        message.setContent(content);
        return message;
    }

    private static AiChatMessage assistant(String content, String toolsJson, String sourcesJson) {
        AiChatMessage message = new AiChatMessage();
        message.setRole(AiChatMessage.ROLE_ASSISTANT);
        message.setContent(content);
        message.setToolsJson(toolsJson);
        message.setSourcesJson(sourcesJson);
        return message;
    }
}
