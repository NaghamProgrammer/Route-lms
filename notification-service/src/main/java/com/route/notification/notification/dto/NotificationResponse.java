package com.route.notification.notification.dto;

import com.route.notification.notification.entity.Notification;
import com.route.notification.notification.entity.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, NotificationType type, String title, String message, boolean read,
                                   LocalDateTime createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.isRead(),
                n.getCreatedAt());
    }
}