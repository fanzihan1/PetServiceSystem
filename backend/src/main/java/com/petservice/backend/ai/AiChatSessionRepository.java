package com.petservice.backend.ai;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AiChatSessionRepository extends JpaRepository<AiChatSession, Long> {
    List<AiChatSession> findByUser_IdOrderByUpdatedAtDesc(Long userId);
    Optional<AiChatSession> findByIdAndUser_Id(Long id, Long userId);
}
