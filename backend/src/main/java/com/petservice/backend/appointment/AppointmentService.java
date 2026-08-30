package com.petservice.backend.appointment;

import com.petservice.backend.catalog.GroomingServiceRepository;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.List;

@Service
public class AppointmentService {
    private final AppointmentRepository appointments; private final PetRepository pets;
    private final GroomingServiceRepository services; private final UserRepository users; private final CurrentUser current;
    public AppointmentService(AppointmentRepository appointments, PetRepository pets, GroomingServiceRepository services,
                              UserRepository users, CurrentUser current) {
        this.appointments=appointments; this.pets=pets; this.services=services; this.users=users; this.current=current;
    }
    public List<AppointmentDtos.Response> listMine() {
        return appointments.findByUserIdOrderByScheduledAtDesc(current.id()).stream().map(this::view).toList();
    }
    @Transactional public AppointmentDtos.Response create(AppointmentDtos.CreateRequest r) {
        var user = users.getReferenceById(current.id());
        var pet = pets.findById(r.petId()).filter(p -> p.getOwner().getId().equals(current.id()))
                .orElseThrow(() -> new IllegalArgumentException("Pet not found"));
        var service = services.findById(r.serviceId()).filter(com.petservice.backend.catalog.GroomingService::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Active grooming service not found"));
        var duration = Duration.ofMinutes(service.getDurationMinutes());
        if (appointments.countByScheduledAtBetween(r.scheduledAt().minus(duration),
                r.scheduledAt().plus(duration)) > 0)
            throw new IllegalArgumentException("Selected time is unavailable");
        Appointment a = new Appointment(); a.setUser(user); a.setPet(pet); a.setService(service);
        a.setScheduledAt(r.scheduledAt()); a.setNotes(r.notes()); return view(appointments.save(a));
    }
    @Transactional public AppointmentDtos.Response cancelMine(Long id) {
        Appointment a = mine(id);
        if (a.getStatus() == AppointmentStatus.COMPLETED) throw new IllegalArgumentException("Completed appointments cannot be cancelled");
        a.setStatus(AppointmentStatus.CANCELLED); return view(a);
    }
    @Transactional public AppointmentDtos.Response updateStatus(Long id, AppointmentDtos.StatusRequest r) {
        Appointment a = appointments.findById(id).orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
        a.setStatus(r.status()); return view(a);
    }
    private Appointment mine(Long id) { return appointments.findById(id).filter(a -> a.getUser().getId().equals(current.id())).orElseThrow(() -> new IllegalArgumentException("Appointment not found")); }
    private AppointmentDtos.Response view(Appointment a) {
        return new AppointmentDtos.Response(a.getId(),a.getPet().getId(),a.getPet().getName(),a.getService().getId(),
                a.getService().getName(),a.getScheduledAt(),a.getStatus(),a.getNotes());
    }
}
