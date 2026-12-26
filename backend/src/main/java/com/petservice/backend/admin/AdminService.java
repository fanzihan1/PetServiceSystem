package com.petservice.backend.admin;

import com.petservice.backend.appointment.Appointment;
import com.petservice.backend.appointment.AppointmentDtos;
import com.petservice.backend.appointment.AppointmentRepository;
import com.petservice.backend.appointment.AppointmentService;
import com.petservice.backend.appointment.AppointmentStatus;
import com.petservice.backend.pet.Pet;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.pet.PetService;
import com.petservice.backend.store.StoreService;
import com.petservice.backend.user.Role;
import com.petservice.backend.user.User;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class AdminService {
    private static final ZoneId STORE_ZONE = StoreService.STORE_ZONE;
    private static final Set<AppointmentStatus> NON_REVENUE_STATUSES = Set.of(
            AppointmentStatus.CANCELLED,
            AppointmentStatus.NO_SHOW
    );

    private final UserRepository users;
    private final PetRepository pets;
    private final PetService petService;
    private final AppointmentRepository appointments;
    private final AppointmentService appointmentService;

    public AdminService(
            UserRepository users,
            PetRepository pets,
            PetService petService,
            AppointmentRepository appointments,
            AppointmentService appointmentService
    ) {
        this.users = users;
        this.pets = pets;
        this.petService = petService;
        this.appointments = appointments;
        this.appointmentService = appointmentService;
    }

    @Transactional(readOnly = true)
    public AdminDtos.Stats stats(int days) {
        int safeDays = (days == 14 || days == 30) ? days : 7;
        LocalDate today = LocalDate.now(STORE_ZONE);
        Instant todayStart = today.atStartOfDay(STORE_ZONE).toInstant();
        Instant tomorrowStart = today.plusDays(1).atStartOfDay(STORE_ZONE).toInstant();
        Instant monthStart = today.withDayOfMonth(1).atStartOfDay(STORE_ZONE).toInstant();
        Instant nextMonthStart = today.withDayOfMonth(1).plusMonths(1).atStartOfDay(STORE_ZONE).toInstant();

        List<Appointment> all = appointments.findAllByOrderByScheduledAtDesc();

        long customerUsers = users.findAll().stream().filter(u -> u.getRole() == Role.USER).count();
        long booked = all.stream().filter(a -> a.getStatus() == AppointmentStatus.BOOKED).count();
        long confirmed = all.stream().filter(a -> a.getStatus() == AppointmentStatus.CONFIRMED).count();
        long completed = all.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
        long cancelled = all.stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count();
        long noShow = all.stream().filter(a -> a.getStatus() == AppointmentStatus.NO_SHOW).count();

        long todayValid = all.stream()
                .filter(a -> !NON_REVENUE_STATUSES.contains(a.getStatus()))
                .filter(a -> !a.getScheduledAt().isBefore(todayStart) && a.getScheduledAt().isBefore(tomorrowStart))
                .count();

        BigDecimal monthRevenue = all.stream()
                .filter(a -> !NON_REVENUE_STATUSES.contains(a.getStatus()))
                .filter(a -> !a.getScheduledAt().isBefore(monthStart) && a.getScheduledAt().isBefore(nextMonthStart))
                .map(this::priceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRevenue = all.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                .map(this::priceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Integer> ratings = all.stream()
                .map(Appointment::getRating)
                .filter(r -> r != null && r >= 1 && r <= 5)
                .toList();
        double averageRating = ratings.isEmpty()
                ? 4.9
                : Math.round(ratings.stream().mapToInt(Integer::intValue).average().orElse(4.9) * 10.0) / 10.0;

        long activeCustomers = all.stream()
                .filter(a -> !NON_REVENUE_STATUSES.contains(a.getStatus()))
                .map(a -> a.getUser().getId())
                .distinct()
                .count();

        return new AdminDtos.Stats(
                customerUsers,
                pets.count(),
                all.size(),
                booked,
                confirmed,
                completed,
                cancelled,
                noShow,
                todayValid,
                monthRevenue,
                totalRevenue,
                all.isEmpty() ? 0 : Math.round((completed * 1000.0 / all.size())) / 10.0,
                averageRating,
                ratings.size(),
                activeCustomers,
                trend(all, today, safeDays, true),
                trend(all, today, safeDays, false),
                serviceDistribution(all),
                storeDistribution(all)
        );
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.Response> appointments() {
        return appointmentService.listAll();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.Customer> customers() {
        List<User> customerUsers = users.findAll().stream()
                .filter(u -> u.getRole() == Role.USER)
                .toList();
        Map<Long, List<Pet>> petsByOwner = pets.findAllByOrderByIdAsc().stream()
                .collect(Collectors.groupingBy(p -> p.getOwner().getId()));
        Map<Long, List<Appointment>> apptsByUser = appointments.findAllByOrderByScheduledAtDesc().stream()
                .collect(Collectors.groupingBy(a -> a.getUser().getId()));

        return customerUsers.stream()
                .map(user -> {
                    List<Pet> customerPets = petsByOwner.getOrDefault(user.getId(), List.of());
                    List<Appointment> customerAppointments = apptsByUser.getOrDefault(user.getId(), List.of());
                    List<Appointment> completedVisits = customerAppointments.stream()
                            .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                            .toList();
                    BigDecimal spent = completedVisits.stream()
                            .map(this::priceOf)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    Instant lastVisit = completedVisits.stream()
                            .map(Appointment::getScheduledAt)
                            .max(Comparator.naturalOrder())
                            .orElse(null);

                    return new AdminDtos.Customer(
                            user.getId(),
                            user.getFullName(),
                            user.getEmail(),
                            user.getPhone(),
                            user.getAddress(),
                            user.getCreatedAt(),
                            customerPets.stream().map(Pet::getName).toList(),
                            customerPets.stream().map(petService::view).toList(),
                            completedVisits.size(),
                            customerAppointments.size(),
                            spent,
                            lastVisit,
                            customerAppointments.stream().limit(8).map(appointmentService::view).toList()
                    );
                })
                .sorted(Comparator.comparing(AdminDtos.Customer::spent).reversed()
                        .thenComparing(AdminDtos.Customer::totalBookings, Comparator.reverseOrder()))
                .toList();
    }

    private BigDecimal priceOf(Appointment item) {
        return item.getPrice() == null ? item.getService().getPrice() : item.getPrice();
    }

    private List<AdminDtos.TrendPoint> trend(List<Appointment> all, LocalDate today, int days, boolean revenue) {
        return IntStream.range(0, days)
                .mapToObj(index -> {
                    int offset = (days - 1) - index;
                    LocalDate date = today.minusDays(offset);
                    Instant start = date.atStartOfDay(STORE_ZONE).toInstant();
                    Instant end = date.plusDays(1).atStartOfDay(STORE_ZONE).toInstant();
                    List<Appointment> daily = all.stream()
                            .filter(item -> !NON_REVENUE_STATUSES.contains(item.getStatus()))
                            .filter(item -> !item.getScheduledAt().isBefore(start) && item.getScheduledAt().isBefore(end))
                            .toList();
                    BigDecimal value = revenue
                            ? daily.stream().map(this::priceOf).reduce(BigDecimal.ZERO, BigDecimal::add)
                            : BigDecimal.valueOf(daily.size());
                    return new AdminDtos.TrendPoint(
                            String.format("%02d/%02d", date.getMonthValue(), date.getDayOfMonth()),
                            value
                    );
                })
                .toList();
    }

    private List<AdminDtos.ServiceDistribution> serviceDistribution(List<Appointment> all) {
        return all.stream()
                .filter(item -> !NON_REVENUE_STATUSES.contains(item.getStatus()))
                .collect(Collectors.groupingBy(item -> item.getService().getName(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(item -> new AdminDtos.ServiceDistribution(item.getKey(), item.getValue()))
                .toList();
    }

    private List<AdminDtos.ServiceDistribution> storeDistribution(List<Appointment> all) {
        return all.stream()
                .filter(item -> !NON_REVENUE_STATUSES.contains(item.getStatus()))
                .collect(Collectors.groupingBy(Appointment::getStoreName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(item -> new AdminDtos.ServiceDistribution(item.getKey(), item.getValue()))
                .toList();
    }
}
