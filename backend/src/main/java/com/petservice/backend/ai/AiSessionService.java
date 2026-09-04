package com.petservice.backend.ai;

import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.user.User;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AiSessionService {
    private final AiChatSessionRepository sessions;
    private final AiChatMessageRepository messages;
    private final CurrentUser currentUser;
    private final EntityManager entityManager;

    public AiSessionService(AiChatSessionRepository sessions, AiChatMessageRepository messages,
                            CurrentUser currentUser, EntityManager entityManager) {
        this.sessions = sessions;
        this.messages = messages;
        this.currentUser = currentUser;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<AiDtos.SessionResponse> list() {
        return sessions.findByUser_IdOrderByUpdatedAtDesc(currentUser.id()).stream()
                .map(s -> new AiDtos.SessionResponse(s.getId(), s.getTitle(), s.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public AiDtos.SessionResponse create(String title) {
        AiChatSession session = new AiChatSession();
        session.setUser(entityManager.getReference(User.class, currentUser.id()));
        String trimmed = title == null ? "" : title.trim();
        session.setTitle(trimmed.isEmpty() ? "新会话" : trimmed);
        sessions.save(session);
        return new AiDtos.SessionResponse(session.getId(), session.getTitle(), session.getUpdatedAt());
    }

    @Transactional(readOnly = true)
    public List<AiDtos.SessionMessageResponse> messages(Long sessionId) {
        AiChatSession session = requireOwned(sessionId, currentUser.id());
        return messages.findBySession_IdOrderByCreatedAtAscIdAsc(session.getId()).stream()
                .map(m -> new AiDtos.SessionMessageResponse(m.getRole(), m.getContent()))
                .toList();
    }

    @Transactional
    public void delete(Long sessionId) {
        sessions.delete(requireOwned(sessionId, currentUser.id()));
    }

    /**
     * 流式接口在异步线程中回调，拿不到 SecurityContext，
     * 所以这两个方法由控制器在请求线程里捕获 userId 后显式传入。
     */
    @Transactional(readOnly = true)
    public Long requireOwnedId(Long userId, Long sessionId) {
        return requireOwned(sessionId, userId).getId();
    }

    @Transactional
    public void appendMessage(Long userId, Long sessionId, String role, String content) {
        AiChatSession session = requireOwned(sessionId, userId);
        AiChatMessage message = new AiChatMessage();
        message.setSession(session);
        message.setRole(role);
        message.setContent(content == null ? "" : (content.length() > 4000 ? content.substring(0, 4000) : content));
        messages.save(message);
        session.setUpdatedAt(Instant.now());
        sessions.save(session);
    }

    private AiChatSession requireOwned(Long sessionId, Long userId) {
        if (sessionId == null) {
            throw new IllegalArgumentException("会话不存在");
        }
        return sessions.findByIdAndUser_Id(sessionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("会话不存在或无权访问"));
    }
}
