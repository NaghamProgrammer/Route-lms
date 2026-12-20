package com.route.notification.notification.controller;

import com.route.notification.common.PageResponse;
import com.route.notification.notification.dto.NotificationResponse;
import com.route.notification.notification.dto.UnreadCountResponse;
import com.route.notification.notification.service.NotificationService;
import com.route.notification.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "My notifications, newest first, paginated (unreadOnly=true to filter)")
    @GetMapping
    public PageResponse<NotificationResponse> list(@RequestParam(defaultValue = "false") boolean unreadOnly,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @AuthenticationPrincipal AuthUser user) {
        return notificationService.list(user.id(), unreadOnly, page, size);
    }

    @Operation(summary = "How many of my notifications are unread")
    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal AuthUser user) {
        return new UnreadCountResponse(notificationService.unreadCount(user.id()));
    }

    @Operation(summary = "Mark one of my notifications as read (owner only, repeatable)")
    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return notificationService.markAsRead(id, user.id());
    }
}