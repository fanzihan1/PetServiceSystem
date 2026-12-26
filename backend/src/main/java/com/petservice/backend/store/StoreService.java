package com.petservice.backend.store;

import com.petservice.backend.appointment.Appointment;
import com.petservice.backend.appointment.AppointmentRepository;
import com.petservice.backend.appointment.AppointmentStatus;
import com.petservice.backend.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class StoreService {
    public static final ZoneId STORE_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Set<AppointmentStatus> INACTIVE_STATUSES = Set.of(
            AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW
    );

    private final StoreRepository stores;
    private final AppointmentRepository appointments;

    public StoreService(StoreRepository stores, AppointmentRepository appointments) {
        this.stores = stores;
        this.appointments = appointments;
    }

    @Transactional(readOnly = true)
    public List<StoreDtos.Response> list() {
        return mapWithMetrics(stores.findByActiveTrueOrderByIdAsc());
    }

    @Transactional(readOnly = true)
    public List<StoreDtos.Response> listAll() {
        return mapWithMetrics(stores.findAllByOrderByActiveDescIdAsc());
    }

    @Transactional
    public StoreDtos.Response create(StoreDtos.Request r) {
        stores.findByNameIgnoreCase(r.name().trim()).ifPresent(existing -> {
            throw new IllegalArgumentException("已存在同名门店");
        });
        Store store = new Store();
        apply(store, r);
        stores.save(store);
        return mapWithMetrics(List.of(store)).get(0);
    }

    @Transactional
    public StoreDtos.Response update(Long id, StoreDtos.Request r) {
        Store store = stores.findById(id)
                .orElseThrow(() -> new NotFoundException("未找到该门店"));
        String oldName = store.getName();
        String newName = r.name().trim();
        stores.findByNameIgnoreCase(newName)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("已存在同名门店");
                });
        apply(store, r);
        // Keep historical appointments aligned if store was renamed
        if (!oldName.equalsIgnoreCase(newName)) {
            appointments.findAllByOrderByScheduledAtDesc().stream()
                    .filter(a -> a.getStoreName() != null && a.getStoreName().equalsIgnoreCase(oldName))
                    .forEach(a -> a.setStoreName(newName));
        }
        return mapWithMetrics(List.of(store)).get(0);
    }

    @Transactional
    public void delete(Long id) {
        Store store = stores.findById(id)
                .orElseThrow(() -> new NotFoundException("未找到该门店"));
        boolean referenced = appointments.findAllByOrderByScheduledAtDesc().stream()
                .anyMatch(a -> a.getStoreName() != null && a.getStoreName().equalsIgnoreCase(store.getName()));
        if (referenced) {
            throw new IllegalArgumentException("该门店已有预约记录，建议将其设为停业而非删除");
        }
        stores.delete(store);
    }

    private void apply(Store s, StoreDtos.Request r) {
        String hours = (r.businessHours() == null || r.businessHours().isBlank())
                ? "09:00-19:00"
                : r.businessHours().trim();
        LocalTime[] parsed = parseHours(hours);
        if (!parsed[1].isAfter(parsed[0].plusMinutes(60))) {
            throw new IllegalArgumentException("结束营业时间需至少晚于开始时间 1 小时");
        }
        s.setName(r.name().trim());
        s.setAddress(r.address().trim());
        s.setPhone(clean(r.phone()));
        s.setDistance(r.distance() == null || r.distance().isBlank() ? "同城直达" : r.distance().trim());
        s.setRating(r.rating() == null ? new BigDecimal("4.9") : r.rating());
        s.setBusinessHours(hours);
        s.setCapacity(r.capacity() == null ? 3 : r.capacity());
        if (r.active() != null) {
            s.setActive(r.active());
        }
        s.setManagerName(clean(r.managerName()));
        s.setDescription(clean(r.description()));
        if (s.getSlots() == null || s.getSlots().isBlank()) {
            s.setSlots("今日可约");
        }
    }

    public static LocalTime[] parseHours(String businessHours) {
        try {
            String raw = (businessHours == null || businessHours.isBlank()) ? "09:00-19:00" : businessHours.trim();
            String[] parts = raw.split("-");
            return new LocalTime[]{LocalTime.parse(parts[0].trim()), LocalTime.parse(parts[1].trim())};
        } catch (Exception ex) {
            return new LocalTime[]{LocalTime.of(9, 0), LocalTime.of(19, 0)};
        }
    }

    private List<StoreDtos.Response> mapWithMetrics(List<Store> storeList) {
        if (storeList.isEmpty()) return List.of();
        ZonedDateTime nowZoned = ZonedDateTime.now(STORE_ZONE);
        LocalDate today = nowZoned.toLocalDate();
        Instant dayStart = today.atStartOfDay(STORE_ZONE).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(STORE_ZONE).toInstant();

        List<Appointment> allAppts = appointments.findAllByOrderByScheduledAtDesc();
        Map<String, List<Appointment>> byStore = allAppts.stream()
                .filter(a -> a.getStoreName() != null)
                .collect(Collectors.groupingBy(a -> a.getStoreName().toLowerCase()));

        return storeList.stream().map(store -> {
            List<Appointment> storeAppts = byStore.getOrDefault(store.getName().toLowerCase(), List.of());
            List<Appointment> todayActive = storeAppts.stream()
                    .filter(a -> !INACTIVE_STATUSES.contains(a.getStatus()))
                    .filter(a -> !a.getScheduledAt().isBefore(dayStart) && a.getScheduledAt().isBefore(dayEnd))
                    .toList();

            List<Integer> ratings = storeAppts.stream()
                    .map(Appointment::getRating)
                    .filter(r -> r != null && r >= 1 && r <= 5)
                    .toList();

            BigDecimal baseRating = store.getRating() == null ? new BigDecimal("4.9") : store.getRating();
            BigDecimal displayRating = baseRating;
            if (!ratings.isEmpty()) {
                double sum = ratings.stream().mapToInt(Integer::intValue).sum();
                // Blend base store rating (weight 3) with verified customer reviews
                double blended = (baseRating.doubleValue() * 3.0 + sum) / (3.0 + ratings.size());
                displayRating = BigDecimal.valueOf(blended).setScale(1, RoundingMode.HALF_UP);
            }

            String dynamicSlots = computeDynamicSlotBadge(store, todayActive, nowZoned);
            return new StoreDtos.Response(
                    store.getId(),
                    store.getName(),
                    store.getAddress(),
                    store.getPhone(),
                    store.getDistance(),
                    displayRating,
                    dynamicSlots,
                    store.getBusinessHours() == null ? "09:00-19:00" : store.getBusinessHours(),
                    store.getCapacity() == null ? 3 : store.getCapacity(),
                    store.isActive(),
                    store.getManagerName(),
                    store.getDescription(),
                    todayActive.size(),
                    ratings.size()
            );
        }).toList();
    }

    private String computeDynamicSlotBadge(Store store, List<Appointment> todayActive, ZonedDateTime now) {
        if (!store.isActive()) return "暂停营业";
        LocalTime[] hours = parseHours(store.getBusinessHours());
        LocalTime open = hours[0];
        LocalTime close = hours[1];
        LocalTime latestBookable = close.minusMinutes(60);

        if (now.toLocalTime().isAfter(latestBookable)) {
            return "明日可约";
        }

        int capacity = store.getCapacity() == null || store.getCapacity() < 1 ? 3 : store.getCapacity();
        LocalTime cursor = now.toLocalTime().isBefore(open)
                ? open
                : LocalTime.of(now.getHour(), now.getMinute() < 30 ? 30 : 0)
                    .plusHours(now.getMinute() >= 30 ? 1 : 0);

        int openWindows = 0;
        while (!cursor.isAfter(latestBookable)) {
            Instant slotStart = ZonedDateTime.of(now.toLocalDate(), cursor, STORE_ZONE).toInstant();
            Instant slotEnd = slotStart.plus(Duration.ofMinutes(60));
            long overlapping = todayActive.stream()
                    .filter(existing -> {
                        int dur = existing.getService() != null && existing.getService().getDurationMinutes() != null
                                ? existing.getService().getDurationMinutes()
                                : 60;
                        Instant existingEnd = existing.getScheduledAt().plus(Duration.ofMinutes(dur));
                        return existing.getScheduledAt().isBefore(slotEnd) && existingEnd.isAfter(slotStart);
                    })
                    .count();
            openWindows += Math.max(0, capacity - (int) overlapping);
            cursor = cursor.plusMinutes(60);
        }

        if (openWindows <= 0) {
            return "今日约满 · 明日可约";
        }
        return "今日余 " + Math.min(openWindows, capacity * 4);
    }

    private String clean(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
