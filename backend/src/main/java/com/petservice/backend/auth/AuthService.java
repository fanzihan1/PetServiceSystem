package com.petservice.backend.auth;

import com.petservice.backend.common.UnauthorizedException;
import com.petservice.backend.security.JwtService;
import com.petservice.backend.user.Role;
import com.petservice.backend.user.User;
import com.petservice.backend.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String phone = request.phone().trim();
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalArgumentException("该邮箱已注册，请直接登录");
        }
        if (users.findByPhone(phone).isPresent()) {
            throw new IllegalArgumentException("该手机号已注册，请直接登录");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(phone);
        user.setRole(Role.USER);
        users.save(user);
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String identifier = normalizeIdentifier(request.email());
        Optional<User> found = identifier.contains("@")
                ? users.findByEmailIgnoreCase(identifier)
                : users.findByPhone(identifier);
        User user = found.orElseThrow(() -> new UnauthorizedException("账号或密码错误"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("账号或密码错误");
        }
        return response(user);
    }

    private String normalizeIdentifier(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if ("admin".equalsIgnoreCase(trimmed)) return "admin@petservice.local";
        if ("user".equalsIgnoreCase(trimmed)) return "user@petservice.local";
        return trimmed;
    }

    private AuthDtos.AuthResponse response(User user) {
        return new AuthDtos.AuthResponse(
                jwt.generate(user.getId(), user.getEmail(), user.getRole().name()),
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAddress(),
                user.getRole().name()
        );
    }
}
