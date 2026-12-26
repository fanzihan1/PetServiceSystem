package com.petservice.backend.ai;

import com.petservice.backend.common.ApiResponse;
import com.petservice.backend.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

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
            @Valid @RequestBody(required = false) AiDtos.CreateSessionRequest request
    ) {
        return ApiResponse.ok(sessionService.create(request == null ? null : request.title()));
    }

    @PatchMapping("/sessions/{id}")
    public ApiResponse<AiDtos.SessionResponse> renameSession(
            @PathVariable Long id,
            @Valid @RequestBody AiDtos.RenameSessionRequest request
    ) {
        return ApiResponse.ok(sessionService.rename(id, request.title()));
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
        service.ensureConfigured();
        Long sessionId = request.sessionId() == null ? null : sessionService.requireOwnedId(userId, request.sessionId());
        List<AiDtos.ChatMessage> history = resolveHistory(userId, sessionId, request.messages());

        String answer = service.chat(userId, request.question(), history);
        if (sessionId != null) {
            sessionService.appendMessage(userId, sessionId, "user", request.question());
            sessionService.appendMessage(userId, sessionId, "assistant", answer);
        }
        return ApiResponse.ok(new AiDtos.ChatResponse(answer));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AiDtos.ChatRequest request) {
        Long userId = currentUser.id();
        service.ensureConfigured();
        Long sessionId = request.sessionId() == null ? null : sessionService.requireOwnedId(userId, request.sessionId());
        List<AiDtos.ChatMessage> history = resolveHistory(userId, sessionId, request.messages());

        if (sessionId != null) {
            sessionService.appendMessage(userId, sessionId, "user", request.question());
        }

        SseEmitter emitter = new SseEmitter(60_000L);
        emitter.onTimeout(emitter::complete);
        emitter.onError(ex -> emitter.complete());
        AtomicReference<Disposable> upstream = new AtomicReference<>();
        emitter.onCompletion(() -> {
            Disposable disposable = upstream.get();
            if (disposable != null) disposable.dispose();
        });

        StringBuilder answer = new StringBuilder();
        try {
            Disposable disposable = service.chatStream(userId, request.question(), history)
                    .subscribe(
                            chunk -> {
                                answer.append(chunk);
                                send(emitter, "message", service.toJsonChunk(chunk));
                            },
                            error -> {
                                send(emitter, "error", error.getMessage() == null ? "AI 管家服务暂时繁忙" : error.getMessage());
                                emitter.complete();
                            },
                            () -> {
                                if (sessionId != null && answer.length() > 0) {
                                    saveAssistantMessage(userId, sessionId, answer.toString());
                                }
                                send(emitter, "done", "[DONE]");
                                emitter.complete();
                            }
                    );
            upstream.set(disposable);
        } catch (Exception ex) {
            send(emitter, "error", ex.getMessage() == null ? "AI 管家服务暂时繁忙" : ex.getMessage());
            emitter.complete();
        }
        return emitter;
    }

    private List<AiDtos.ChatMessage> resolveHistory(Long userId, Long sessionId, List<AiDtos.ChatMessage> clientMessages) {
        if (clientMessages != null && !clientMessages.isEmpty()) {
            return clientMessages;
        }
        if (sessionId != null) {
            return sessionService.historyForPrompt(userId, sessionId);
        }
        return List.of();
    }

    private void saveAssistantMessage(Long userId, Long sessionId, String content) {
        try {
            sessionService.appendMessage(userId, sessionId, "assistant", content);
        } catch (Exception ignored) {
            // Do not interrupt stream completion on persistence error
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
