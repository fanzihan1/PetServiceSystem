package com.petservice.backend.admin;

import com.petservice.backend.appointment.AppointmentDtos;
import com.petservice.backend.common.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/stats")
    public ApiResponse<AdminDtos.Stats> stats(@RequestParam(defaultValue = "7") int days) {
        return ApiResponse.ok(service.stats(days));
    }

    @GetMapping("/appointments")
    public ApiResponse<List<AppointmentDtos.Response>> appointments() {
        return ApiResponse.ok(service.appointments());
    }

    @GetMapping("/customers")
    public ApiResponse<List<AdminDtos.Customer>> customers() {
        return ApiResponse.ok(service.customers());
    }
}
