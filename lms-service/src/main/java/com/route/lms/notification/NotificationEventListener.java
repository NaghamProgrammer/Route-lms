package com.route.lms.notification;

import com.route.lms.assignment.event.SubmissionGradedEvent;
import com.route.lms.certificate.event.CertificateIssuedEvent;
import com.route.lms.enrollment.event.EnrollmentConfirmedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationClient notificationClient;

    // AFTER_COMMIT: nothing is sent for work that was rolled back
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEnrollmentConfirmed(EnrollmentConfirmedEvent e) {
        notificationClient.send("ENROLLMENT_CONFIRMED", Map.of(
                "userId", e.studentId(), "courseTitle", e.courseTitle(), "cohortName", e.cohortName()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmissionGraded(SubmissionGradedEvent e) {
        notificationClient.send("SUBMISSION_GRADED", Map.of(
                "userId", e.studentId(), "assignmentTitle", e.assignmentTitle(), "finalScore", e.finalScore()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCertificateIssued(CertificateIssuedEvent e) {
        notificationClient.send("CERTIFICATE_ISSUED", Map.of(
                "userId", e.studentId(), "courseTitle", e.courseTitle(),
                "verificationCode", e.verificationCode()));
    }
}