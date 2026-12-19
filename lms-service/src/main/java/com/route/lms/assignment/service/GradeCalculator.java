package com.route.lms.assignment.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class GradeCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private GradeCalculator() {
    }

    /** One assignment of a cohort. finalScore is null when the student has no graded submission. */
    public record AssignmentResult(int maxScore, BigDecimal finalScore) {
    }

    /**
     * Final grade = sum of the student's final scores / sum of all max scores * 100.
     * A missing submission counts as 0. The result always has 2 decimals, rounded HALF_UP.
     */
    public static BigDecimal calculate(List<AssignmentResult> results) {
        BigDecimal totalMax = results.stream()
                .map(r -> BigDecimal.valueOf(r.maxScore()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalMax.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal totalEarned = results.stream()
                .map(r -> r.finalScore() == null ? BigDecimal.ZERO : r.finalScore())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // Multiply first and divide last, so rounding happens only once
        return totalEarned.multiply(HUNDRED).divide(totalMax, 2, RoundingMode.HALF_UP);
    }

    /** score reduced by penaltyPercent, to 2 decimals HALF_UP. */
    public static BigDecimal applyPenalty(BigDecimal score, int penaltyPercent) {
        if (penaltyPercent < 0 || penaltyPercent > 100) {
            throw new IllegalArgumentException("penaltyPercent must be between 0 and 100");
        }
        return score.multiply(BigDecimal.valueOf(100L - penaltyPercent))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }
}