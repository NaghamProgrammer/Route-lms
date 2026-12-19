package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Component("rejectLatePolicy")
public class RejectLatePolicy implements LatePolicyStrategy {

    @Override
    public boolean evaluateLateness(Assignment assignment, LocalDateTime submittedAt) {
        if (isLate(assignment, submittedAt)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "DEADLINE_PASSED",
                    "The deadline for this assignment has passed");
        }
        return false;
    }

    @Override
    public BigDecimal finalScore(BigDecimal score, boolean late, Assignment assignment) {
        return score.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Integer resolvePenaltyPercent(Integer requestedPercent) {
        return null; // this policy has no penalty, so anything sent is ignored
    }
}