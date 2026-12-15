package com.route.lms.user.service;

import com.route.lms.common.exception.ApiException;
import com.route.lms.user.dto.RegisterRequest;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        return UserResponse.from(createUser(request.fullName(), request.email(),
                request.password(), request.phone(), Role.STUDENT));
    }


    @Transactional
    public UserResponse createInstructor(RegisterRequest request) {
        return UserResponse.from(createUser(request.fullName(), request.email(),
                request.password(), request.phone(), Role.INSTRUCTOR));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return userRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
    }

    // Shared with "create instructor" later, so it takes the role as a parameter
    User createUser(String fullName, String email, String rawPassword, String phone, Role role) {
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email is already registered");
        }
        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setPhone(phone);
        user.setRole(role);
        User saved = userRepository.save(user);
        log.info("User created: id={}, role={}", saved.getId(), role);
        return saved;
    }
}