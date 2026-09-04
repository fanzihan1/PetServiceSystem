package com.petservice.backend.user;

import com.petservice.backend.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public ApiResponse<UserDtos.ProfileResponse> profile() {
        return ApiResponse.ok(service.profile());
    }

    @PutMapping("/me")
    public ApiResponse<UserDtos.ProfileResponse> update(@Valid @RequestBody UserDtos.ProfileRequest request) {
        return ApiResponse.ok(service.update(request));
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> updatePassword(@Valid @RequestBody UserDtos.PasswordRequest request) {
        service.updatePassword(request);
        return ApiResponse.ok(null);
    }
}
