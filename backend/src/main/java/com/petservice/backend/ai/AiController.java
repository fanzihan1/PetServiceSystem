package com.petservice.backend.ai;

import com.petservice.backend.common.ApiResponse;
import com.petservice.backend.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import reactor.core.Disposable;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final AiService service;
    private final AiSessionService sessionService;
    private final CurrentUser currentUser;

    public AiController(AiService service, AiSessionService sessionService, CurrentUser currentUser) {
        this.service = service;
        this.sessionService = sessionService;
        this.currentUser = currentUser;
    }

    @GetMapping("/sessions")
    public ApiResponse<List<AiDtos.SessionResponse>> sessions() {
        return ApiResponse.ok(sessionService.list());
    }

    @PostMapping("/sessions")
    public ApiResponse<AiDtos.SessionResponse> createSession(
            @Valid @RequestBody(required = false) AiDtos.CreateSessionRequest request) {
        return ApiResponse.ok(sessionService.create(request == null ? null : request.title()));
    }

    @GetMapping("/sessions/{id}/messages")
    public ApiResponse<List<AiDtos.SessionMessageResponse>> sessionMessages(@PathVariable Long id) {
        return ApiResponse.ok(sessionService.messages(id));
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> deleteSession(@PathVariable Long id) {
        sessionService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/chat")
    public ApiResponse<AiDtos.ChatResponse> chat(@Valid @RequestBody AiDtos.ChatRequest request) {
        Long userId = currentUser.id();
        Long sessionId = request.sessionId() == null ? null : sessionService.requireOwnedId(userId, request.sessionId());
        String answer = service.chat(request.question(), request.messages());
        if (sessionId != null) {
            sessionService.appendMessage(userId, sessionId, "user", request.question());
            sessionService.appendMessage(userId, sessionId, "assistant", answer);
        }
        return ApiResponse.ok(new AiDtos.ChatResponse(answer));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AiDtos.ChatRequest request) {
        // 会话校验与消息持久化涉及 SecurityContext，必须在请求线程完成，
        // 下面的订阅回调运行在异步线程里，只能使用这里捕获的 userId/sessionId
        Long userId = currentUser.id();
        Long sessionId = request.sessionId() == null ? null : sessionService.requireOwnedId(userId, request.sessionId());
        if (sessionId != null) {
            sessionService.appendMessage(userId, sessionId, "user", request.question());
        }

        SseEmitter emitter = new SseEmitter(40_000L);
        emitter.onTimeout(emitter::complete);
        emitter.onError(ex -> emitter.complete());
        AtomicReference<Disposable> upstream = new AtomicReference<>();
        emitter.onCompletion(() -> {
            Disposable disposable = upstream.get();
            if (disposable != null) disposable.dispose();
        });
        StringBuilder answer = new StringBuilder();
        try {
            Disposable disposable = service.chatStream(request.question(), request.messages() == null ? List.of() : request.messages())
                    .subscribe(
                            chunk -> {
                                answer.append(chunk);
                                send(emitter, "message", chunk);
                            },
                            error -> {
                                send(emitter, "error", error.getMessage() == null ? "DeepSeek 服务暂时不可用" : error.getMessage());
                                emitter.complete();
                            },
                            () -> {
                                if (sessionId != null && answer.length() > 0) {
                                    saveAssistantMessage(userId, sessionId, answer.toString());
                                }
                                send(emitter, "done", "[DONE]");
                                emitter.complete();
                            });
            upstream.set(disposable);
        } catch (Exception ex) {
            send(emitter, "error", ex.getMessage() == null ? "DeepSeek 服务暂时不可用" : ex.getMessage());
            emitter.complete();
        }
        return emitter;
    }

    private void saveAssistantMessage(Long userId, Long sessionId, String content) {
        try {
            sessionService.appendMessage(userId, sessionId, "assistant", content);
        } catch (Exception ignored) {
            // 持久化失败不影响已经把回答推给用户
        }
    }

    private void send(SseEmitter emitter, String event, String data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.TEXT_PLAIN));
        } catch (Exception ex) {
            emitter.completeWithError(ex);
        }
    }
}
