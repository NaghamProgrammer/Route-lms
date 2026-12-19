package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RosterEntryResponse(Long enrollmentId, Long studentId, String studentName, String email,
                                  EnrollmentStatus status, LocalDateTime enrolledAt, BigDecimal finalGrade) {

    public static RosterEntryResponse from(Enrollment e) {
        return new RosterEntryResponse(e.getId(), e.getStudent().getId(), e.getStudent().getFullName(),
                e.getStudent().getEmail(), e.getStatus(), e.getEnrolledAt(), e.getFinalGrade());
    }
}