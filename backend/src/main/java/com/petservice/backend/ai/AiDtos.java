package com.petservice.backend.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.List;

public final class AiDtos {
    private AiDtos() {}

    public record ChatRequest(
            @NotBlank(message = "请输入问题")
            @Size(max = 800, message = "问题不能超过 800 个字符") String question,
            @Valid @Size(max = 20, message = "对话记录不能超过 20 条") List<ChatMessage> messages,
            Long sessionId
    ) {}

    public record ChatMessage(
            @NotBlank(message = "消息角色不能为空") String role,
            @NotBlank(message = "消息内容不能为空") @Size(max = 4000, message = "消息内容不能超过 4000 个字符") String content
    ) {}

    public record ChatResponse(String answer) {}

    public record CreateSessionRequest(@Size(max = 120, message = "标题不能超过 120 个字符") String title) {}

    public record SessionResponse(Long id, String title, java.time.Instant updatedAt) {}

    public record SessionMessageResponse(String role, String content) {}
}
