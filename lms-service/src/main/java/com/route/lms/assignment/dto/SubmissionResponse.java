package com.route.lms.assignment.dto;

import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SubmissionResponse(Long id, Long assignmentId, String assignmentTitle, Long studentId,
                                 String studentName, String content, LocalDateTime submittedAt, boolean late,
                                 BigDecimal score, BigDecimal finalScore, String feedback,
                                 SubmissionStatus status) {

    public static SubmissionResponse from(Submission s) {
        return new SubmissionResponse(s.getId(), s.getAssignment().getId(), s.getAssignment().getTitle(),
                s.getStudent().getId(), s.getStudent().getFullName(), s.getContent(), s.getSubmittedAt(),
                s.isLate(), s.getScore(), s.getFinalScore(), s.getFeedback(), s.getStatus());
    }
}