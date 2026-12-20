package com.route.notification.notification.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

// The "type" field in the JSON decides which record is created
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = NotificationEvent.EnrollmentConfirmed.class, name = "ENROLLMENT_CONFIRMED"),
        @JsonSubTypes.Type(value = NotificationEvent.SubmissionGraded.class, name = "SUBMISSION_GRADED"),
        @JsonSubTypes.Type(value = NotificationEvent.CertificateIssued.class, name = "CERTIFICATE_ISSUED")
})
public sealed interface NotificationEvent {

    Long userId();

    record EnrollmentConfirmed(@NotNull Long userId, @NotBlank String courseTitle, @NotBlank String cohortName)
            implements NotificationEvent {
    }

    record SubmissionGraded(@NotNull Long userId, @NotBlank String assignmentTitle, @NotNull BigDecimal finalScore)
            implements NotificationEvent {
    }

    record CertificateIssued(@NotNull Long userId, @NotBlank String courseTitle, @NotBlank String verificationCode)
            implements NotificationEvent {
    }
}