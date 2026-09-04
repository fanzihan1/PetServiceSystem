package com.petservice.backend.admin;

import com.petservice.backend.appointment.*;
import com.petservice.backend.pet.Pet;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {
    private final UserRepository users; private final PetRepository pets; private final AppointmentRepository appointments;
    private final AppointmentService appointmentService;
    public AdminService(UserRepository users, PetRepository pets, AppointmentRepository appointments,
                        AppointmentService appointmentService) {
        this.users=users; this.pets=pets; this.appointments=appointments; this.appointmentService=appointmentService;
    }
    @Transactional(readOnly = true)
    public AdminDtos.Stats stats() {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant todayStart = today.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant tomorrow = todayStart.plus(1, ChronoUnit.DAYS);
        Instant monthStart = today.withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<Appointment> all = appointments.findAllByOrderByScheduledAtDesc();
        List<Appointment> monthAppointments = all.stream()
                .filter(item -> !item.getScheduledAt().isBefore(monthStart))
                .toList();
        BigDecimal monthRevenue = monthAppointments.stream()
                .filter(item -> item.getStatus() != AppointmentStatus.CANCELLED)
                .map(item -> item.getPrice() == null ? item.getService().getPrice() : item.getPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long completed = all.stream().filter(item -> item.getStatus() == AppointmentStatus.COMPLETED).count();
        long activeCustomers = all.stream().map(item -> item.getUser().getId()).distinct().count();
        return new AdminDtos.Stats(
                users.count(), pets.count(), all.size(),
                all.stream().filter(item -> item.getStatus() == AppointmentStatus.BOOKED).count(),
                appointments.countByScheduledAtBetween(todayStart, tomorrow),
                monthRevenue,
                all.isEmpty() ? 0 : completed * 100.0 / all.size(),
                activeCustomers,
                trend(all, now, true),
                trend(all, now, false),
                distribution(all)
        );
    }

    @Transactional(readOnly = true)
    public List<com.petservice.backend.appointment.AppointmentDtos.Response> appointments() {
        return appointmentService.listAll();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.Customer> customers() {
        List<Pet> allPets = pets.findAll();
        List<Appointment> allAppointments = appointments.findAllByOrderByScheduledAtDesc();
        return users.findAll().stream()
                .filter(user -> user.getRole() == com.petservice.backend.user.Role.USER)
                .map(user -> {
                    List<Pet> customerPets = allPets.stream()
                            .filter(pet -> pet.getOwner().getId().equals(user.getId()))
                            .toList();
                    List<Appointment> customerAppointments = allAppointments.stream()
                            .filter(item -> item.getUser().getId().equals(user.getId()))
                            .toList();
                    BigDecimal spent = customerAppointments.stream()
                            .filter(item -> item.getStatus() != AppointmentStatus.CANCELLED)
                            .map(item -> item.getPrice() == null ? item.getService().getPrice() : item.getPrice())
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new AdminDtos.Customer(
                            user.getId(), user.getFullName(), user.getPhone(),
                            customerPets.stream().map(Pet::getName).toList(),
                            customerAppointments.size(), spent,
                            customerAppointments.stream().map(Appointment::getScheduledAt).findFirst().orElse(null)
                    );
                })
                .toList();
    }

    private List<AdminDtos.TrendPoint> trend(List<Appointment> all, Instant now, boolean revenue) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return java.util.stream.IntStream.rangeClosed(0, 6)
                .mapToObj(index -> {
                    int offset = 6 - index;
                    LocalDate date = today.minusDays(offset);
                    Instant start = date.atStartOfDay().toInstant(ZoneOffset.UTC);
                    Instant end = start.plus(1, ChronoUnit.DAYS);
                    List<Appointment> daily = all.stream()
                            .filter(item -> !item.getScheduledAt().isBefore(start) && item.getScheduledAt().isBefore(end))
                            .filter(item -> item.getStatus() != AppointmentStatus.CANCELLED)
                            .toList();
                    BigDecimal value = revenue
                            ? daily.stream().map(item -> item.getPrice() == null ? item.getService().getPrice() : item.getPrice())
                                .reduce(BigDecimal.ZERO, BigDecimal::add)
                            : BigDecimal.valueOf(daily.size());
                    return new AdminDtos.TrendPoint(String.format("%02d/%02d", date.getMonthValue(), date.getDayOfMonth()), value);
                })
                .toList();
    }

    private List<AdminDtos.ServiceDistribution> distribution(List<Appointment> all) {
        return all.stream()
                .filter(item -> item.getStatus() != AppointmentStatus.CANCELLED)
                .collect(Collectors.groupingBy(item -> item.getService().getName(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(item -> new AdminDtos.ServiceDistribution(item.getKey(), item.getValue()))
                .toList();
    }
}
