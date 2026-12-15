package com.route.lms.auth.service;

import com.route.lms.auth.dto.LoginRequest;
import com.route.lms.auth.dto.LoginResponse;
import com.route.lms.common.exception.ApiException;
import com.route.lms.security.JwtService;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();

        if (loginAttemptService.isBlocked(email)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_LOGIN_ATTEMPTS",
                    "Too many failed login attempts. Please try again later");
        }

        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (AuthenticationException ex) {
            loginAttemptService.recordFailure(email);
            log.warn("Failed login attempt for {}", email);
            // Same message for a wrong email and a wrong password
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }

        loginAttemptService.reset(email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid email or password"));
        log.info("User logged in: id={}", user.getId());
        return new LoginResponse(jwtService.generateToken(user), "Bearer", jwtService.getExpiresInSeconds());
    }
}