package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.LatePolicy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

@Component
public class LatePolicyFactory {

    private final Map<LatePolicy, LatePolicyStrategy> strategies = new EnumMap<>(LatePolicy.class);

    public LatePolicyFactory(@Qualifier("rejectLatePolicy") LatePolicyStrategy rejectLate,
                             @Qualifier("fixedPenaltyPolicy") LatePolicyStrategy fixedPenalty) {
        strategies.put(LatePolicy.REJECT_LATE, rejectLate);
        strategies.put(LatePolicy.FIXED_PENALTY, fixedPenalty);
    }

    public LatePolicyStrategy forPolicy(LatePolicy policy) {
        return strategies.get(policy);
    }
}