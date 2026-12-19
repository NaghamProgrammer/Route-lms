package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.service.GradeCalculator;
import com.route.lms.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Component("fixedPenaltyPolicy")
public class FixedPenaltyPolicy implements LatePolicyStrategy {

    @Override
    public boolean evaluateLateness(Assignment assignment, LocalDateTime submittedAt) {
        return isLate(assignment, submittedAt); // accepted, only marked as late
    }

    @Override
    public BigDecimal finalScore(BigDecimal score, boolean late, Assignment assignment) {
        return late
                ? GradeCalculator.applyPenalty(score, assignment.getPenaltyPercent())
                : score.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Integer resolvePenaltyPercent(Integer requestedPercent) {
        if (requestedPercent == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PENALTY_REQUIRED",
                    "penaltyPercent is required when the late policy is FIXED_PENALTY");
        }
        return requestedPercent;
    }
}