package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface LatePolicyStrategy {

    /** Called when a submission arrives. Returns whether it is late, or throws if it must be rejected. */
    boolean evaluateLateness(Assignment assignment, LocalDateTime submittedAt);

    /** The score after the policy is applied. */
    BigDecimal finalScore(BigDecimal score, boolean late, Assignment assignment);

    /** Checks and normalises the penalty percent given when an assignment is created. */
    Integer resolvePenaltyPercent(Integer requestedPercent);

    default boolean isLate(Assignment assignment, LocalDateTime submittedAt) {
        return submittedAt.isAfter(assignment.getDueAt());
    }
}