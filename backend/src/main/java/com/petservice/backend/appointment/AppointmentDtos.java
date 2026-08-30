package com.petservice.backend.appointment;
import jakarta.validation.constraints.*; import java.time.Instant;
public final class AppointmentDtos {
    private AppointmentDtos() {}
    public record CreateRequest(@NotNull Long petId, @NotNull Long serviceId, @Future Instant scheduledAt, String notes) {}
    public record StatusRequest(@NotNull AppointmentStatus status) {}
    public record Response(Long id, Long petId, String petName, Long serviceId, String serviceName,
                           Instant scheduledAt, AppointmentStatus status, String notes) {}
}
