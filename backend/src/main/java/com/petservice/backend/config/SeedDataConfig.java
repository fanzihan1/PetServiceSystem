package com.petservice.backend.config;

import com.petservice.backend.catalog.*;
import com.petservice.backend.appointment.*;
import com.petservice.backend.pet.*;
import com.petservice.backend.user.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;

@Configuration
public class SeedDataConfig {
    @Bean CommandLineRunner seed(UserRepository users, GroomingServiceRepository services,
                                 PetRepository pets, AppointmentRepository appointments, PasswordEncoder encoder) {
        return args -> {
            if (users.count() == 0) {
                User admin = new User(); admin.setEmail("admin@petservice.local"); admin.setFullName("System Admin");
                admin.setPasswordHash(encoder.encode("Admin123!")); admin.setRole(com.petservice.backend.user.Role.ADMIN); users.save(admin);
                User demo = new User(); demo.setEmail("user@petservice.local"); demo.setFullName("Demo User");
                demo.setPasswordHash(encoder.encode("User123!")); demo.setRole(com.petservice.backend.user.Role.USER); users.save(demo);
            }
            if (services.count() == 0) {
                add(services, "Bath & Brush", "A relaxing bath, blow dry, and brush-out.", 60, "35.00");
                add(services, "Full Groom", "Bath, haircut, nail trim, and ear cleaning.", 120, "65.00");
                add(services, "Nail Trim", "Quick and gentle nail trim.", 20, "15.00");
            }
            if (pets.count() == 0) {
                User demo = users.findByEmailIgnoreCase("user@petservice.local").orElseThrow();
                Pet pet = new Pet(); pet.setOwner(demo); pet.setName("Mochi"); pet.setSpecies("Dog");
                pet.setBreed("Corgi"); pet.setAgeYears(3); pet.setNotes("Friendly demo pet"); pets.save(pet);
            }
            if (appointments.count() == 0) {
                User demo = users.findByEmailIgnoreCase("user@petservice.local").orElseThrow();
                Pet pet = pets.findByOwnerIdOrderByName(demo.getId()).get(0);
                GroomingService service = services.findByActiveTrueOrderByName().get(0);
                Appointment appointment = new Appointment(); appointment.setUser(demo); appointment.setPet(pet);
                appointment.setService(service); appointment.setStatus(AppointmentStatus.BOOKED);
                appointment.setScheduledAt(Instant.now().plus(2, ChronoUnit.DAYS)); appointment.setNotes("Demo booking");
                appointments.save(appointment);
            }
        };
    }
    private void add(GroomingServiceRepository repo, String name, String description, int duration, String price) {
        GroomingService service = new GroomingService(); service.setName(name); service.setDescription(description);
        service.setDurationMinutes(duration); service.setPrice(new BigDecimal(price)); service.setActive(true); repo.save(service);
    }
}
