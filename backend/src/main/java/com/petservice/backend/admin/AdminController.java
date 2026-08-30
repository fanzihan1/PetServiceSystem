package com.petservice.backend.admin;

import com.petservice.backend.common.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin") @PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService service; public AdminController(AdminService service) { this.service=service; }
    @GetMapping("/stats") public ApiResponse<AdminDtos.Stats> stats() { return ApiResponse.ok(service.stats()); }
}
