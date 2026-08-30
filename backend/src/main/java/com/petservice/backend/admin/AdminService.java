package com.petservice.backend.admin;

import com.petservice.backend.appointment.*;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import java.time.*;

@Service
public class AdminService {
    private final UserRepository users; private final PetRepository pets; private final AppointmentRepository appointments;
    public AdminService(UserRepository users, PetRepository pets, AppointmentRepository appointments) { this.users=users; this.pets=pets; this.appointments=appointments; }
    public AdminDtos.Stats stats() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant start = today.atStartOfDay().toInstant(ZoneOffset.UTC);
        return new AdminDtos.Stats(users.count(), pets.count(), appointments.count(),
                appointments.countByStatus(AppointmentStatus.BOOKED), appointments.countByScheduledAtBetween(start, start.plus(1, java.time.temporal.ChronoUnit.DAYS)));
    }
}
