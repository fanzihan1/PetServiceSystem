package com.petservice.backend.appointment;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.*;
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByUserIdOrderByScheduledAtDesc(Long userId);
    List<Appointment> findAllByOrderByScheduledAtDesc();
    long countByStatus(AppointmentStatus status);
    long countByScheduledAtBetween(Instant start, Instant end);
    boolean existsByPetId(Long petId);
    List<Appointment> findByStoreNameIgnoreCaseAndStatusNotAndScheduledAtBetween(
            String storeName, AppointmentStatus status, Instant start, Instant end);
}
