package com.route.lms.cohort.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;

public record LeaderboardEntryResponse(int rank, Long studentId, String studentName, BigDecimal finalGrade,
                                       EnrollmentStatus status) {

    public static LeaderboardEntryResponse of(int rank, Enrollment e) {
        return new LeaderboardEntryResponse(rank, e.getStudent().getId(), e.getStudent().getFullName(),
                e.getFinalGrade(), e.getStatus());
    }
}