package com.petservice.backend.user;

import com.petservice.backend.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepository users;
    private final CurrentUser current;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, CurrentUser current, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.current = current;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserDtos.ProfileResponse profile() {
        return view(currentUser());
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
        user.setAddress(request.address() == null ? null : request.address().trim());
        return view(user);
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
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private UserDtos.ProfileResponse view(User user) {
        return new UserDtos.ProfileResponse(
                user.getId(), user.getEmail(), user.getFullName(),
                user.getPhone(), user.getAddress(), user.getRole()
        );
    }
}
