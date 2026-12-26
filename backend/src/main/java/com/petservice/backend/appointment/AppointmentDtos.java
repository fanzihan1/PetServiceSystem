package com.petservice.backend.appointment;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AppointmentDtos {
    private AppointmentDtos() {}

    public record CreateRequest(
            @NotNull(message = "请选择预约宠物")
            Long petId,

            @NotNull(message = "请选择护理服务")
            Long serviceId,

            @NotBlank(message = "请选择预约门店")
            @Size(max = 120, message = "门店名称不能超过 120 个字符")
            String storeName,

            @NotNull(message = "请选择预约时间")
            @Future(message = "预约时间必须晚于当前时间")
            Instant scheduledAt,

            @Size(max = 500, message = "备注不能超过 500 个字符")
            String notes
    ) {}

    public record RescheduleRequest(
            @NotBlank(message = "请选择预约门店")
            @Size(max = 120, message = "门店名称不能超过 120 个字符")
            String storeName,

            @NotNull(message = "请选择新的预约时间")
            @Future(message = "改期时间必须晚于当前时间")
            Instant scheduledAt,

            @Size(max = 500, message = "备注不能超过 500 个字符")
            String notes
    ) {}

    public record CancelRequest(
            @NotBlank(message = "请选择或填写取消原因")
            @Size(max = 255, message = "取消原因不能超过 255 个字符")
            String reason
    ) {}

    public record ReviewRequest(
            @NotNull(message = "请选择星级评分")
            @Min(value = 1, message = "评分最低 1 星")
            @Max(value = 5, message = "评分最高 5 星")
            Integer rating,

            @NotBlank(message = "请写下您的体验评价")
            @Size(max = 500, message = "评价内容不能超过 500 个字符")
            String comment
    ) {}

    public record StatusRequest(
            @NotNull(message = "请指定预约状态")
            AppointmentStatus status,

            @Size(max = 500, message = "护理小结不能超过 500 个字符")
            String groomerNote,

            @Size(max = 255, message = "取消原因不能超过 255 个字符")
            String cancellationReason
    ) {}

    public record Response(
            Long id,
            Long userId,
            String userName,
            String userPhone,
            Long petId,
            String petName,
            String petSpecies,
            String petBreed,
            Long serviceId,
            String serviceName,
            Integer durationMinutes,
            String storeName,
            BigDecimal price,
            Instant scheduledAt,
            AppointmentStatus status,
            String notes,
            String cancellationReason,
            String groomerNote,
            Integer rating,
            String reviewComment,
            Instant reviewedAt
    ) {}

    public record TimeSlot(
            String time,
            Instant scheduledAt,
            boolean available,
            int remainingSlots,
            int capacity,
            String reason
    ) {}

    public record AvailabilityResponse(
            String storeName,
            String date,
            String businessHours,
            int capacity,
            int durationMinutes,
            List<TimeSlot> slots
    ) {}

    public record PublicReview(
            Long appointmentId,
            String customerName,
            String petName,
            String petSpecies,
            String petBreed,
            String serviceName,
            String storeName,
            int rating,
            String comment,
            Instant reviewedAt
    ) {}
}
