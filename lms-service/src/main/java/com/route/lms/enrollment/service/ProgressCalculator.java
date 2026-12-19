package com.route.lms.enrollment.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    // completed lessons / total lessons * 100, rounded to a whole number
    public static int percent(long completed, long total) {
        if (total <= 0) {
            return 0;
        }
        int percent = BigDecimal.valueOf(completed * 100L)
                .divide(BigDecimal.valueOf(total), 0, RoundingMode.HALF_UP)
                .intValue();
        return Math.min(percent, 100);
    }
}