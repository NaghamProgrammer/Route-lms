package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EnrollmentResponse(Long id, Long cohortId, String cohortName, Long courseId, String courseTitle,
                                 EnrollmentStatus status, LocalDateTime enrolledAt, BigDecimal finalGrade,
                                 int progressPercent) {

    public static EnrollmentResponse of(Enrollment e, int progressPercent) {
        return new EnrollmentResponse(e.getId(), e.getCohort().getId(), e.getCohort().getName(),
                e.getCohort().getCourse().getId(), e.getCohort().getCourse().getTitle(),
                e.getStatus(), e.getEnrolledAt(), e.getFinalGrade(), progressPercent);
    }
}