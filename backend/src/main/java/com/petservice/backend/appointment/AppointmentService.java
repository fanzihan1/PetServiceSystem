package com.petservice.backend.appointment;

import com.petservice.backend.catalog.GroomingServiceRepository;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.store.StoreRepository;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.math.BigDecimal;
import java.util.List;

@Service
public class AppointmentService {
    private final AppointmentRepository appointments; private final PetRepository pets;
    private final GroomingServiceRepository services; private final StoreRepository stores;
    private final UserRepository users; private final CurrentUser current;
    public AppointmentService(AppointmentRepository appointments, PetRepository pets, GroomingServiceRepository services,
                              StoreRepository stores, UserRepository users, CurrentUser current) {
        this.appointments=appointments; this.pets=pets; this.services=services; this.stores=stores;
        this.users=users; this.current=current;
    }
    @Transactional(readOnly = true)
    public List<AppointmentDtos.Response> listMine() {
        return appointments.findByUserIdOrderByScheduledAtDesc(current.id()).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.Response> listAll() {
        return appointments.findAllByOrderByScheduledAtDesc().stream().map(this::view).toList();
    }
    @Transactional public AppointmentDtos.Response create(AppointmentDtos.CreateRequest r) {
        var user = users.getReferenceById(current.id());
        var pet = pets.findById(r.petId()).filter(p -> p.getOwner().getId().equals(current.id()))
                .orElseThrow(() -> new IllegalArgumentException("Pet not found"));
        var service = services.findById(r.serviceId()).filter(com.petservice.backend.catalog.GroomingService::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Active grooming service not found"));
        String storeName = r.storeName().trim();
        stores.findByNameIgnoreCase(storeName)
                .orElseThrow(() -> new IllegalArgumentException("所选门店不存在"));
        validateBusinessHours(r.scheduledAt(), service.getDurationMinutes());
        Instant requestedEnd = r.scheduledAt().plus(Duration.ofMinutes(service.getDurationMinutes()));
        boolean unavailable = appointments.findByStoreNameIgnoreCaseAndStatusNotAndScheduledAtBetween(
                        storeName, AppointmentStatus.CANCELLED, r.scheduledAt().minus(Duration.ofHours(4)), requestedEnd)
                .stream()
                .anyMatch(existing -> {
                    Instant existingEnd = existing.getScheduledAt()
                            .plus(Duration.ofMinutes(existing.getService().getDurationMinutes()));
                    return existing.getScheduledAt().isBefore(requestedEnd) && existingEnd.isAfter(r.scheduledAt());
                });
        if (unavailable) throw new IllegalArgumentException("所选时段已被预约，请更换时间");
        Appointment a = new Appointment(); a.setUser(user); a.setPet(pet); a.setService(service);
        a.setStoreName(storeName); a.setPrice(service.getPrice());
        a.setScheduledAt(r.scheduledAt()); a.setNotes(r.notes() == null ? null : r.notes().trim()); return view(appointments.save(a));
    }
    @Transactional public AppointmentDtos.Response cancelMine(Long id, AppointmentDtos.CancelRequest request) {
        Appointment a = mine(id);
        if (a.getStatus() == AppointmentStatus.COMPLETED) throw new IllegalArgumentException("Completed appointments cannot be cancelled");
        if (a.getStatus() == AppointmentStatus.CANCELLED) throw new IllegalArgumentException("预约已经取消");
        a.setStatus(AppointmentStatus.CANCELLED);
        a.setCancellationReason(request.reason().trim());
        return view(a);
    }
    @Transactional public AppointmentDtos.Response updateStatus(Long id, AppointmentDtos.StatusRequest r) {
        Appointment a = appointments.findById(id).orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
        a.setStatus(r.status()); return view(a);
    }
    private Appointment mine(Long id) { return appointments.findById(id).filter(a -> a.getUser().getId().equals(current.id())).orElseThrow(() -> new IllegalArgumentException("Appointment not found")); }
    private void validateBusinessHours(Instant scheduledAt, int durationMinutes) {
        ZoneId storeZone = ZoneId.of("Asia/Shanghai");
        ZonedDateTime start = scheduledAt.atZone(storeZone);
        ZonedDateTime end = start.plusMinutes(durationMinutes);
        LocalTime opening = LocalTime.of(9, 0);
        LocalTime closing = LocalTime.of(19, 0);
        if (start.toLocalTime().isBefore(opening) || end.toLocalTime().isAfter(closing)) {
            throw new IllegalArgumentException("预约需安排在门店营业时间 09:00-19:00 内");
        }
    }
    private AppointmentDtos.Response view(Appointment a) {
        BigDecimal price = a.getPrice() == null ? a.getService().getPrice() : a.getPrice();
        return new AppointmentDtos.Response(a.getId(), a.getUser().getId(), a.getUser().getFullName(),
                a.getPet().getId(),a.getPet().getName(),a.getService().getId(),
                a.getService().getName(),a.getStoreName(),price,a.getScheduledAt(),a.getStatus(),a.getNotes(),
                a.getCancellationReason());
    }
}
