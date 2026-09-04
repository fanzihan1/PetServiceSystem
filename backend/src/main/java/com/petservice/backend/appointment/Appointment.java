package com.petservice.backend.appointment;

import com.petservice.backend.catalog.GroomingService;
import com.petservice.backend.pet.Pet;
import com.petservice.backend.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="appointments") @Getter @Setter @NoArgsConstructor
public class Appointment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="user_id") private User user;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="pet_id") private Pet pet;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="service_id") private GroomingService service;
    @Column(nullable=false) private Instant scheduledAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private AppointmentStatus status = AppointmentStatus.BOOKED;
    @Column(name="store_name", nullable=false) private String storeName = "滨江旗舰店";
    @Column(nullable=false, precision=10, scale=2) private java.math.BigDecimal price = java.math.BigDecimal.ZERO;
    private String notes;
    @Column(name="cancellation_reason")
    private String cancellationReason;
    @Column(nullable=false) private Instant createdAt = Instant.now();
}
