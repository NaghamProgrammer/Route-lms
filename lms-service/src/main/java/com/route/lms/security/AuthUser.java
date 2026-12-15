package com.route.lms.security;

import com.route.lms.user.entity.Role;

public record AuthUser(Long id, String email, String fullName, Role role) {
}