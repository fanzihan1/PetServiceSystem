package com.petservice.backend.auth;

import com.petservice.backend.security.JwtService;
import com.petservice.backend.user.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) { this.users=users; this.encoder=encoder; this.jwt=jwt; }
    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String phone = request.phone().trim();
        if (users.findByEmailIgnoreCase(email).isPresent()) throw new IllegalArgumentException("该邮箱已注册");
        if (users.findByPhone(phone).isPresent()) throw new IllegalArgumentException("该手机号已注册");
        User user = new User(); user.setEmail(email); user.setPasswordHash(encoder.encode(request.password()));
        user.setFullName(request.fullName().trim()); user.setPhone(phone); user.setRole(Role.USER); users.save(user);
        return response(user);
    }
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim()).orElseThrow(() -> new IllegalArgumentException("邮箱或密码错误"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) throw new IllegalArgumentException("邮箱或密码错误");
        return response(user);
    }
    private AuthDtos.AuthResponse response(User user) {
        return new AuthDtos.AuthResponse(jwt.generate(user.getId(), user.getEmail(), user.getRole().name()),
                user.getId(), user.getEmail(), user.getFullName(), user.getPhone(), user.getAddress(),
                user.getRole().name());
    }
}
