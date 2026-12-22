package com.route.lms.notification;

import com.route.lms.assignment.event.SubmissionGradedEvent;
import com.route.lms.certificate.event.CertificateIssuedEvent;
import com.route.lms.enrollment.event.EnrollmentConfirmedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationClient notificationClient;

    // AFTER_COMMIT: nothing is sent for work that was rolled back
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEnrollmentConfirmed(EnrollmentConfirmedEvent e) {
        send("ENROLLMENT_CONFIRMED", e.studentId(), Map.of(
                "userId", e.studentId(), "courseTitle", e.courseTitle(), "cohortName", e.cohortName()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmissionGraded(SubmissionGradedEvent e) {
        send("SUBMISSION_GRADED", e.studentId(), Map.of(
                "userId", e.studentId(), "assignmentTitle", e.assignmentTitle(), "finalScore", e.finalScore()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCertificateIssued(CertificateIssuedEvent e) {
        send("CERTIFICATE_ISSUED", e.studentId(), Map.of(
                "userId", e.studentId(), "courseTitle", e.courseTitle(),
                "verificationCode", e.verificationCode()));
    }

    // An exception in an after-commit listener travels back to the caller of the request,
    // even though the data is already saved. So nothing is allowed to escape from here.
    private void send(String type, Long userId, Map<String, Object> fields) {
        try {
            notificationClient.send(type, fields);
        } catch (RuntimeException ex) {
            log.warn("Notification {} for user {} could not be sent: {}", type, userId, ex.toString());
        }
    }
}