package com.route.lms.user.repository;

import com.route.lms.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

import com.route.lms.user.entity.Role;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
    boolean existsByRole(Role role);
}