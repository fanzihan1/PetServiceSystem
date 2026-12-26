package com.petservice.backend.appointment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    @EntityGraph(attributePaths = {"user", "pet", "service"})
    List<Appointment> findByUserIdOrderByScheduledAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "pet", "service"})
    List<Appointment> findAllByOrderByScheduledAtDesc();

    @EntityGraph(attributePaths = {"user", "pet", "service"})
    Optional<Appointment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"user", "pet", "service"})
    List<Appointment> findByStoreNameIgnoreCaseAndStatusNotInAndScheduledAtBetween(
            String storeName, Collection<AppointmentStatus> excludedStatuses, Instant start, Instant end);

    @EntityGraph(attributePaths = {"service"})
    List<Appointment> findByPetIdAndStatusNotInAndScheduledAtBetween(
            Long petId, Collection<AppointmentStatus> excludedStatuses, Instant start, Instant end);

    @EntityGraph(attributePaths = {"user", "pet", "service"})
    List<Appointment> findTop12ByRatingIsNotNullOrderByReviewedAtDesc();

    long countByStatus(AppointmentStatus status);

    boolean existsByPetId(Long petId);

    boolean existsByServiceId(Long serviceId);
}
