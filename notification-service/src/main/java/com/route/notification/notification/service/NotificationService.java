package com.route.notification.notification.service;

import com.route.notification.common.ApiException;
import com.route.notification.common.PageResponse;
import com.route.notification.notification.dto.NotificationEvent;
import com.route.notification.notification.dto.NotificationResponse;
import com.route.notification.notification.entity.Notification;
import com.route.notification.notification.entity.NotificationType;
import com.route.notification.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_MESSAGE_LENGTH = 500;

    private final NotificationRepository notificationRepository;

    private record Content(NotificationType type, String title, String message) {
    }

    @Transactional
    public NotificationResponse create(NotificationEvent event) {
        Content content = contentFor(event);
        Notification notification = new Notification();
        notification.setUserId(event.userId());
        notification.setType(content.type());
        notification.setTitle(content.title());
        notification.setMessage(abbreviate(content.message()));
        Notification saved = notificationRepository.save(notification);
        log.info("Notification created: id={} type={} user={}", saved.getId(), saved.getType(), saved.getUserId());
        return NotificationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, boolean unreadOnly, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("createdAt").descending().and(Sort.by("id").descending()));
        Page<Notification> result = unreadOnly
                ? notificationRepository.findByUserIdAndRead(userId, false, pageable)
                : notificationRepository.findByUserId(userId, pageable);
        return PageResponse.from(result.map(NotificationResponse::from));
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndRead(userId, false);
    }

    // Owner only: someone else's notification looks exactly like a missing one (404).
    // Calling it twice is fine.
    @Transactional
    public NotificationResponse markAsRead(Long id, Long userId) {
        Notification notification = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    // Pattern-matching switch over the sealed interface: the compiler checks every case is covered
    private Content contentFor(NotificationEvent event) {
        return switch (event) {
            case NotificationEvent.EnrollmentConfirmed e -> new Content(
                    NotificationType.ENROLLMENT_CONFIRMED,
                    "Enrollment confirmed",
                    "You are enrolled in '" + e.courseTitle() + "' (" + e.cohortName() + ").");
            case NotificationEvent.SubmissionGraded s -> new Content(
                    NotificationType.SUBMISSION_GRADED,
                    "Submission graded",
                    "Your submission for '" + s.assignmentTitle() + "' was graded. Final score: "
                            + s.finalScore().toPlainString() + ".");
            case NotificationEvent.CertificateIssued c -> new Content(
                    NotificationType.CERTIFICATE_ISSUED,
                    "Certificate issued",
                    "Congratulations! You earned a certificate for '" + c.courseTitle()
                            + "'. Verification code: " + c.verificationCode() + ".");
        };
    }

    private String abbreviate(String text) {
        return text.length() <= MAX_MESSAGE_LENGTH ? text : text.substring(0, MAX_MESSAGE_LENGTH - 3) + "...";
    }
}