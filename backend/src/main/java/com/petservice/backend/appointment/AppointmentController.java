package com.petservice.backend.appointment;

import com.petservice.backend.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service; public AppointmentController(AppointmentService service) { this.service=service; }
    @GetMapping public ApiResponse<List<AppointmentDtos.Response>> listMine() { return ApiResponse.ok(service.listMine()); }
    @PostMapping public ApiResponse<AppointmentDtos.Response> create(@Valid @RequestBody AppointmentDtos.CreateRequest r) { return ApiResponse.ok(service.create(r)); }
    @PostMapping("/{id}/cancel") public ApiResponse<AppointmentDtos.Response> cancel(@PathVariable Long id, @Valid @RequestBody AppointmentDtos.CancelRequest request) { return ApiResponse.ok(service.cancelMine(id, request)); }
    @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<AppointmentDtos.Response> status(@PathVariable Long id, @Valid @RequestBody AppointmentDtos.StatusRequest r) { return ApiResponse.ok(service.updateStatus(id,r)); }
}
