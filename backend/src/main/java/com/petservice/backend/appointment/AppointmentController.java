package com.petservice.backend.appointment;

import com.petservice.backend.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AppointmentDtos.Response>> listMine() {
        return ApiResponse.ok(service.listMine());
    }

    @GetMapping("/availability")
    public ApiResponse<AppointmentDtos.AvailabilityResponse> availability(
            @RequestParam String storeName,
            @RequestParam(required = false) Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long excludeAppointmentId
    ) {
        return ApiResponse.ok(service.availability(storeName, serviceId, date, excludeAppointmentId));
    }

    @GetMapping("/reviews")
    public ApiResponse<List<AppointmentDtos.PublicReview>> reviews() {
        return ApiResponse.ok(service.listRecentReviews());
    }

    @PostMapping
    public ApiResponse<AppointmentDtos.Response> create(@Valid @RequestBody AppointmentDtos.CreateRequest r) {
        return ApiResponse.ok(service.create(r));
    }

    @PutMapping("/{id}/reschedule")
    public ApiResponse<AppointmentDtos.Response> reschedule(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDtos.RescheduleRequest request
    ) {
        return ApiResponse.ok(service.rescheduleMine(id, request));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<AppointmentDtos.Response> cancel(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDtos.CancelRequest request
    ) {
        return ApiResponse.ok(service.cancelMine(id, request));
    }

    @PostMapping("/{id}/review")
    public ApiResponse<AppointmentDtos.Response> review(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDtos.ReviewRequest request
    ) {
        return ApiResponse.ok(service.reviewMine(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AppointmentDtos.Response> status(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDtos.StatusRequest r
    ) {
        return ApiResponse.ok(service.updateStatus(id, r));
    }
}
