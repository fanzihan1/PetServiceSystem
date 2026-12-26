package com.petservice.backend.appointment;

import com.petservice.backend.catalog.GroomingService;
import com.petservice.backend.catalog.GroomingServiceRepository;
import com.petservice.backend.common.NotFoundException;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.store.Store;
import com.petservice.backend.store.StoreRepository;
import com.petservice.backend.store.StoreService;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class AppointmentService {
    private static final ZoneId STORE_ZONE = StoreService.STORE_ZONE;
    private static final Set<AppointmentStatus> NON_BLOCKING_STATUSES = Set.of(
            AppointmentStatus.CANCELLED,
            AppointmentStatus.NO_SHOW
    );

    private final AppointmentRepository appointments;
    private final PetRepository pets;
    private final GroomingServiceRepository services;
    private final StoreRepository stores;
    private final UserRepository users;
    private final CurrentUser current;

    public AppointmentService(
            AppointmentRepository appointments,
            PetRepository pets,
            GroomingServiceRepository services,
            StoreRepository stores,
            UserRepository users,
            CurrentUser current
    ) {
        this.appointments = appointments;
        this.pets = pets;
        this.services = services;
        this.stores = stores;
        this.users = users;
        this.current = current;
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.Response> listMine() {
        return appointments.findByUserIdOrderByScheduledAtDesc(current.id()).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.Response> listAll() {
        return appointments.findAllByOrderByScheduledAtDesc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.PublicReview> listRecentReviews() {
        return appointments.findTop12ByRatingIsNotNullOrderByReviewedAtDesc().stream()
                .filter(a -> a.getReviewComment() != null && !a.getReviewComment().isBlank())
                .map(a -> new AppointmentDtos.PublicReview(
                        a.getId(),
                        maskName(a.getUser().getFullName()),
                        a.getPet().getName(),
                        a.getPet().getSpecies(),
                        a.getPet().getBreed(),
                        a.getService().getName(),
                        a.getStoreName(),
                        a.getRating(),
                        a.getReviewComment(),
                        a.getReviewedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentDtos.AvailabilityResponse availability(
            String storeName,
            Long serviceId,
            LocalDate date,
            Long excludeAppointmentId
    ) {
        Store store = requireActiveStore(storeName);
        int durationMinutes = 60;
        if (serviceId != null) {
            durationMinutes = services.findById(serviceId)
                    .map(GroomingService::getDurationMinutes)
                    .orElse(60);
        }

        LocalTime[] hours = StoreService.parseHours(store.getBusinessHours());
        LocalTime open = hours[0];
        LocalTime close = hours[1];
        int capacity = store.getCapacity() == null || store.getCapacity() < 1 ? 3 : store.getCapacity();

        Instant windowStart = date.atStartOfDay(STORE_ZONE).minusHours(12).toInstant();
        Instant windowEnd = date.plusDays(1).atStartOfDay(STORE_ZONE).toInstant();
        List<Appointment> dayBookings = appointments.findByStoreNameIgnoreCaseAndStatusNotInAndScheduledAtBetween(
                store.getName(), NON_BLOCKING_STATUSES, windowStart, windowEnd
        );

        Instant now = Instant.now();
        List<AppointmentDtos.TimeSlot> slots = new ArrayList<>();
        LocalTime cursor = open;
        while (!cursor.plusMinutes(durationMinutes).isAfter(close)) {
            Instant slotStart = ZonedDateTime.of(date, cursor, STORE_ZONE).toInstant();
            Instant slotEnd = slotStart.plus(Duration.ofMinutes(durationMinutes));

            long overlapping = dayBookings.stream()
                    .filter(existing -> excludeAppointmentId == null || !existing.getId().equals(excludeAppointmentId))
                    .filter(existing -> overlaps(existing, slotStart, slotEnd))
                    .count();

            int remaining = Math.max(0, capacity - (int) overlapping);
            boolean past = !slotStart.isAfter(now.plusSeconds(300));
            boolean available = !past && remaining > 0;
            String reason = past ? "已过预约时间" : (remaining == 0 ? "该时段工位已满" : "可预约");

            slots.add(new AppointmentDtos.TimeSlot(
                    String.format("%02d:%02d", cursor.getHour(), cursor.getMinute()),
                    slotStart,
                    available,
                    past ? 0 : remaining,
                    capacity,
                    reason
            ));
            cursor = cursor.plusMinutes(30);
        }

        return new AppointmentDtos.AvailabilityResponse(
                store.getName(),
                date.toString(),
                store.getBusinessHours(),
                capacity,
                durationMinutes,
                slots
        );
    }

    @Transactional
    public synchronized AppointmentDtos.Response create(AppointmentDtos.CreateRequest r) {
        var user = users.getReferenceById(current.id());
        var pet = pets.findById(r.petId())
                .filter(p -> p.getOwner().getId().equals(current.id()))
                .orElseThrow(() -> new NotFoundException("未找到该宠物档案"));
        var service = services.findById(r.serviceId())
                .filter(GroomingService::isActive)
                .orElseThrow(() -> new NotFoundException("所选护理服务不存在或已下架"));
        Store store = requireActiveStore(r.storeName());

        validateScheduleAndConflicts(store, pet.getId(), service.getDurationMinutes(), r.scheduledAt(), null);

        Appointment a = new Appointment();
        a.setUser(user);
        a.setPet(pet);
        a.setService(service);
        a.setStoreName(store.getName());
        a.setPrice(service.getPrice());
        a.setScheduledAt(r.scheduledAt());
        a.setNotes(clean(r.notes()));
        Appointment saved = appointments.save(a);
        return view(appointments.findWithDetailsById(saved.getId()).orElse(saved));
    }

    @Transactional
    public synchronized AppointmentDtos.Response rescheduleMine(Long id, AppointmentDtos.RescheduleRequest r) {
        Appointment a = mine(id);
        if (a.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("已完成的预约无法改期");
        }
        if (a.getStatus() == AppointmentStatus.CANCELLED || a.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new IllegalArgumentException("已取消或逾期的预约无法改期，请重新发起预约");
        }
        Store store = requireActiveStore(r.storeName());
        validateScheduleAndConflicts(store, a.getPet().getId(), a.getService().getDurationMinutes(), r.scheduledAt(), a.getId());

        a.setStoreName(store.getName());
        a.setScheduledAt(r.scheduledAt());
        if (r.notes() != null) {
            a.setNotes(clean(r.notes()));
        }
        return view(a);
    }

    @Transactional
    public AppointmentDtos.Response cancelMine(Long id, AppointmentDtos.CancelRequest request) {
        Appointment a = mine(id);
        if (a.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("已完成服务的预约无法取消");
        }
        if (a.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalArgumentException("该预约已经取消");
        }
        if (a.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new IllegalArgumentException("该预约已标记为未到店，无法取消");
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        a.setCancellationReason(request.reason().trim());
        return view(a);
    }

    @Transactional
    public AppointmentDtos.Response reviewMine(Long id, AppointmentDtos.ReviewRequest request) {
        Appointment a = mine(id);
        if (a.getStatus() != AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("仅已完成护理的预约单可发表评价");
        }
        a.setRating(request.rating());
        a.setReviewComment(request.comment().trim());
        a.setReviewedAt(Instant.now());
        return view(a);
    }

    @Transactional
    public synchronized AppointmentDtos.Response updateStatus(Long id, AppointmentDtos.StatusRequest r) {
        Appointment a = appointments.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("未找到该预约记录"));

        boolean reopening = NON_BLOCKING_STATUSES.contains(a.getStatus()) && !NON_BLOCKING_STATUSES.contains(r.status());
        if (reopening && a.getScheduledAt().isAfter(Instant.now())) {
            stores.findByNameIgnoreCase(a.getStoreName()).ifPresent(store ->
                    validateScheduleAndConflicts(store, a.getPet().getId(), a.getService().getDurationMinutes(), a.getScheduledAt(), a.getId())
            );
        }

        a.setStatus(r.status());
        if (r.groomerNote() != null) {
            a.setGroomerNote(clean(r.groomerNote()));
        }
        if (r.status() == AppointmentStatus.CANCELLED) {
            if (r.cancellationReason() != null && !r.cancellationReason().isBlank()) {
                a.setCancellationReason(r.cancellationReason().trim());
            } else if (a.getCancellationReason() == null || a.getCancellationReason().isBlank()) {
                a.setCancellationReason("门店后台协调取消");
            }
        } else if (!NON_BLOCKING_STATUSES.contains(r.status())) {
            a.setCancellationReason(null);
        }
        return view(a);
    }

    private Store requireActiveStore(String storeName) {
        if (storeName == null || storeName.isBlank()) {
            throw new IllegalArgumentException("请选择预约门店");
        }
        Store store = stores.findByNameIgnoreCase(storeName.trim())
                .orElseThrow(() -> new NotFoundException("所选门店不存在"));
        if (!store.isActive()) {
            throw new IllegalArgumentException("所选门店当前暂停营业，请更换其他门店");
        }
        return store;
    }

    private void validateScheduleAndConflicts(
            Store store,
            Long petId,
            int durationMinutes,
            Instant scheduledAt,
            Long excludeAppointmentId
    ) {
        ZonedDateTime start = scheduledAt.atZone(STORE_ZONE);
        ZonedDateTime end = start.plusMinutes(durationMinutes);

        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new IllegalArgumentException("单次护理不可跨日预约，请选择更早的时段");
        }

        LocalTime[] hours = StoreService.parseHours(store.getBusinessHours());
        LocalTime opening = hours[0];
        LocalTime closing = hours[1];
        if (start.toLocalTime().isBefore(opening) || end.toLocalTime().isAfter(closing)) {
            throw new IllegalArgumentException("预约及护理结束时间需在门店营业时间 " + store.getBusinessHours() + " 内");
        }

        Instant requestedEnd = scheduledAt.plus(Duration.ofMinutes(durationMinutes));
        Instant lookbackStart = scheduledAt.minus(Duration.ofHours(10));

        // 1. Check pet overlap across ALL stores
        boolean petBusy = appointments.findByPetIdAndStatusNotInAndScheduledAtBetween(
                        petId, NON_BLOCKING_STATUSES, lookbackStart, requestedEnd)
                .stream()
                .filter(existing -> excludeAppointmentId == null || !existing.getId().equals(excludeAppointmentId))
                .anyMatch(existing -> overlaps(existing, scheduledAt, requestedEnd));
        if (petBusy) {
            throw new IllegalArgumentException("该爱宠在此时间段已有其他有效预约，请勿重复预约");
        }

        // 2. Check store concurrent capacity
        int capacity = store.getCapacity() == null || store.getCapacity() < 1 ? 3 : store.getCapacity();
        long storeOverlaps = appointments.findByStoreNameIgnoreCaseAndStatusNotInAndScheduledAtBetween(
                        store.getName(), NON_BLOCKING_STATUSES, lookbackStart, requestedEnd)
                .stream()
                .filter(existing -> excludeAppointmentId == null || !existing.getId().equals(excludeAppointmentId))
                .filter(existing -> overlaps(existing, scheduledAt, requestedEnd))
                .count();
        if (storeOverlaps >= capacity) {
            throw new IllegalArgumentException("所选时段门店 " + capacity + " 个美容工位均已约满，请更换其他时段");
        }
    }

    private boolean overlaps(Appointment existing, Instant requestedStart, Instant requestedEnd) {
        int dur = existing.getService() != null && existing.getService().getDurationMinutes() != null
                ? existing.getService().getDurationMinutes()
                : 60;
        Instant existingEnd = existing.getScheduledAt().plus(Duration.ofMinutes(dur));
        return existing.getScheduledAt().isBefore(requestedEnd) && existingEnd.isAfter(requestedStart);
    }

    private Appointment mine(Long id) {
        return appointments.findWithDetailsById(id)
                .filter(a -> a.getUser().getId().equals(current.id()))
                .orElseThrow(() -> new NotFoundException("未找到该预约记录"));
    }

    private String maskName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "匿名宠主";
        String trimmed = fullName.trim();
        if (trimmed.length() == 1) return trimmed + "*";
        return trimmed.charAt(0) + "*" + (trimmed.length() > 2 ? trimmed.substring(trimmed.length() - 1) : "");
    }

    private String clean(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }

    public AppointmentDtos.Response view(Appointment a) {
        BigDecimal price = a.getPrice() == null ? a.getService().getPrice() : a.getPrice();
        return new AppointmentDtos.Response(
                a.getId(),
                a.getUser().getId(),
                a.getUser().getFullName(),
                a.getUser().getPhone(),
                a.getPet().getId(),
                a.getPet().getName(),
                a.getPet().getSpecies(),
                a.getPet().getBreed(),
                a.getService().getId(),
                a.getService().getName(),
                a.getService().getDurationMinutes(),
                a.getStoreName(),
                price,
                a.getScheduledAt(),
                a.getStatus(),
                a.getNotes(),
                a.getCancellationReason(),
                a.getGroomerNote(),
                a.getRating(),
                a.getReviewComment(),
                a.getReviewedAt()
        );
    }
}
