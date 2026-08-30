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
        if (users.findByEmailIgnoreCase(request.email()).isPresent()) throw new IllegalArgumentException("Email is already registered");
        User user = new User(); user.setEmail(request.email().toLowerCase()); user.setPasswordHash(encoder.encode(request.password()));
        user.setFullName(request.fullName()); user.setPhone(request.phone()); user.setRole(Role.USER); users.save(user);
        return response(user);
    }
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email()).orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) throw new IllegalArgumentException("Invalid email or password");
        return response(user);
    }
    private AuthDtos.AuthResponse response(User user) {
        return new AuthDtos.AuthResponse(jwt.generate(user.getId(), user.getEmail(), user.getRole().name()),
                user.getId(), user.getEmail(), user.getFullName(), user.getRole().name());
    }
}
