package com.route.notification.notification.repository;

import com.route.notification.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserId(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndRead(Long userId, boolean read, Pageable pageable);

    long countByUserIdAndRead(Long userId, boolean read);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}