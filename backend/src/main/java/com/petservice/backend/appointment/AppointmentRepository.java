package com.petservice.backend.appointment;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.*;
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByUserIdOrderByScheduledAtDesc(Long userId);
    long countByStatus(AppointmentStatus status);
    long countByScheduledAtBetween(Instant start, Instant end);
}
