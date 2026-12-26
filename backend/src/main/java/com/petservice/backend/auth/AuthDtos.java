package com.petservice.backend.auth;

import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @Email(message = "请输入有效的邮箱地址")
            @NotBlank(message = "邮箱不能为空")
            @Size(max = 255, message = "邮箱长度不能超过 255 个字符")
            String email,

            @NotBlank(message = "密码不能为空")
            @Size(min = 8, max = 72, message = "密码长度需为 8-72 位")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "密码必须同时包含字母和数字")
            String password,

            @NotBlank(message = "姓名不能为空")
            @Size(max = 120, message = "姓名不能超过 120 个字符")
            String fullName,

            @NotBlank(message = "手机号不能为空")
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入有效的 11 位手机号")
            String phone
    ) {}

    public record LoginRequest(
            @NotBlank(message = "请输入邮箱或手机号")
            String email,

            @NotBlank(message = "请输入登录密码")
            String password
    ) {}

    public record AuthResponse(
            String token,
            Long userId,
            String email,
            String fullName,
            String phone,
            String address,
            String role
    ) {}
}
