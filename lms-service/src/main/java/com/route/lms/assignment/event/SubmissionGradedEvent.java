package com.route.lms.assignment.event;

import java.math.BigDecimal;

public record SubmissionGradedEvent(Long submissionId, Long studentId, String assignmentTitle, BigDecimal finalScore) {
}