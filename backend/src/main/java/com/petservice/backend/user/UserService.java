package com.petservice.backend.user;

import com.petservice.backend.common.NotFoundException;
import com.petservice.backend.security.CurrentUser;
import com.petservice.backend.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;
    private final CurrentUser current;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository users, CurrentUser current, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.current = current;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public UserDtos.ProfileResponse profile() {
        return view(currentUser(), null);
    }

    @Transactional
    public UserDtos.ProfileResponse update(UserDtos.ProfileRequest request) {
        User user = currentUser();
        String email = request.email().trim().toLowerCase();
        String phone = request.phone().trim();
        users.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("该邮箱已被其他账户使用");
                });
        users.findByPhone(phone)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("该手机号已被其他账户使用");
                });
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setAddress(request.address() == null || request.address().isBlank() ? null : request.address().trim());
        String refreshedToken = jwtService.generate(user.getId(), user.getEmail(), user.getRole().name());
        return view(user, refreshedToken);
    }

    @Transactional
    public void updatePassword(UserDtos.PasswordRequest request) {
        User user = currentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("当前密码不正确");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new IllegalArgumentException("新密码不能与当前密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    private User currentUser() {
        return users.findById(current.id())
                .orElseThrow(() -> new NotFoundException("用户不存在"));
    }

    private UserDtos.ProfileResponse view(User user, String refreshedToken) {
        return new UserDtos.ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAddress(),
                user.getRole(),
                refreshedToken
        );
    }
}
