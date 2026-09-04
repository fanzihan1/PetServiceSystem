package com.petservice.backend.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public final class UserDtos {
    private UserDtos() {}

    public record ProfileRequest(
            @NotBlank(message = "姓名不能为空") @Size(max = 120, message = "姓名不能超过 120 个字符") String fullName,
            @Email(message = "请输入有效的邮箱地址") @NotBlank(message = "邮箱不能为空") String email,
            @NotBlank(message = "手机号不能为空")
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入有效的 11 位手机号") String phone,
            @Size(max = 255, message = "地址不能超过 255 个字符") String address
    ) {}

    public record ProfileResponse(
            Long id,
            String email,
            String fullName,
            String phone,
            String address,
            Role role
    ) {}

    public record PasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8) String newPassword
    ) {}
}
