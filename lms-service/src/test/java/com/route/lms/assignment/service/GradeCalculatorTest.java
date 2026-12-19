package com.route.lms.assignment.service;

import com.route.lms.assignment.service.GradeCalculator.AssignmentResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GradeCalculatorTest {

    @Test
    @DisplayName("no submissions: every assignment counts as 0, so the grade is 0.00")
    void noSubmissions() {
        List<AssignmentResult> results = List.of(
                new AssignmentResult(100, null),
                new AssignmentResult(50, null));

        assertThat(GradeCalculator.calculate(results)).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    @DisplayName("a cohort without assignments gives 0.00 and never divides by zero")
    void noAssignments() {
        assertThat(GradeCalculator.calculate(List.of())).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    @DisplayName("a missing submission counts as 0: 80 of 100 plus a missing 100 is 40.00")
    void missingSubmissionCountsAsZero() {
        List<AssignmentResult> results = List.of(
                new AssignmentResult(100, new BigDecimal("80")),
                new AssignmentResult(100, null));

        assertThat(GradeCalculator.calculate(results)).isEqualTo(new BigDecimal("40.00"));
    }

    @Test
    @DisplayName("full marks everywhere give 100.00")
    void fullMarks() {
        List<AssignmentResult> results = List.of(
                new AssignmentResult(100, new BigDecimal("100")),
                new AssignmentResult(50, new BigDecimal("50")));

        assertThat(GradeCalculator.calculate(results)).isEqualTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("a late submission with a 10% penalty: 80 becomes 72.00 and lowers the grade")
    void lateSubmissionWithPenalty() {
        BigDecimal reduced = GradeCalculator.applyPenalty(new BigDecimal("80"), 10);
        assertThat(reduced).isEqualTo(new BigDecimal("72.00"));

        List<AssignmentResult> results = List.of(
                new AssignmentResult(100, reduced),
                new AssignmentResult(50, new BigDecimal("50")));

        // (72 + 50) / 150 * 100 = 81.333... -> 81.33
        assertThat(GradeCalculator.calculate(results)).isEqualTo(new BigDecimal("81.33"));
    }

    @Test
    @DisplayName("the penalty rounds HALF_UP: 10.05 reduced by 50% is 5.025, which becomes 5.03")
    void penaltyRoundsHalfUp() {
        assertThat(GradeCalculator.applyPenalty(new BigDecimal("10.05"), 50))
                .isEqualTo(new BigDecimal("5.03"));
    }

    @Test
    @DisplayName("rounding to 2 decimals: 2 of 3 is 66.67")
    void roundsToTwoDecimals() {
        List<AssignmentResult> results = List.of(new AssignmentResult(3, new BigDecimal("2")));

        assertThat(GradeCalculator.calculate(results)).isEqualTo(new BigDecimal("66.67"));
    }

    @Test
    @DisplayName("rounding is HALF_UP, not banker's rounding: 0.125 becomes 0.13")
    void roundsHalfUp() {
        List<AssignmentResult> results = List.of(new AssignmentResult(8, new BigDecimal("0.01")));

        assertThat(GradeCalculator.calculate(results)).isEqualTo(new BigDecimal("0.13"));
    }
}