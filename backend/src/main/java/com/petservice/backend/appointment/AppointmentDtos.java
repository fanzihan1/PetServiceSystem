package com.petservice.backend.appointment;
import jakarta.validation.constraints.*; import java.time.Instant;
public final class AppointmentDtos {
    private AppointmentDtos() {}
    public record CreateRequest(@NotNull Long petId, @NotNull Long serviceId,
                                @NotBlank @Size(max = 120) String storeName,
                                @NotNull @Future Instant scheduledAt,
                                @Size(max = 500) String notes) {}
    public record CancelRequest(@NotBlank @Size(max = 255) String reason) {}
    public record StatusRequest(@NotNull AppointmentStatus status) {}
    public record Response(Long id, Long userId, String userName, Long petId, String petName,
                           Long serviceId, String serviceName, String storeName, java.math.BigDecimal price,
                           Instant scheduledAt, AppointmentStatus status, String notes, String cancellationReason) {}
}
