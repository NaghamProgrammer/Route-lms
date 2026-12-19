package com.route.lms.assignment.repository;

import java.math.BigDecimal;

public record SubmissionScoreRow(Long studentId, Long assignmentId, BigDecimal finalScore) {
}