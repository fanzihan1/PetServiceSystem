package com.petservice.backend.ai;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiChatMessageRepository extends JpaRepository<AiChatMessage, Long> {
    List<AiChatMessage> findBySession_IdOrderByCreatedAtAscIdAsc(Long sessionId);
}
