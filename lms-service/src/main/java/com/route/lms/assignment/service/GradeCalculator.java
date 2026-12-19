package com.route.lms.assignment.service;

import java.math.BigDecimal;
import java.util.List;

public final class GradeCalculator {

    private GradeCalculator() {
    }

    /** One assignment of a cohort. finalScore is null when the student has no graded submission. */
    public record AssignmentResult(int maxScore, BigDecimal finalScore) {
    }

    public static BigDecimal calculate(List<AssignmentResult> results) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public static BigDecimal applyPenalty(BigDecimal score, int penaltyPercent) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}