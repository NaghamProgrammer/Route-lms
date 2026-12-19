package com.route.lms.assignment.dto;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;

import java.time.LocalDateTime;

public record AssignmentResponse(Long id, Long cohortId, String title, String description, Integer maxScore,
                                 LocalDateTime dueAt, LatePolicy latePolicy, Integer penaltyPercent) {

    public static AssignmentResponse from(Assignment a) {
        return new AssignmentResponse(a.getId(), a.getCohort().getId(), a.getTitle(), a.getDescription(),
                a.getMaxScore(), a.getDueAt(), a.getLatePolicy(), a.getPenaltyPercent());
    }
}