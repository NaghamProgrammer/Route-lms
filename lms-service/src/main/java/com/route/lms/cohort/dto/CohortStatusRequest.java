package com.route.lms.cohort.dto;

import com.route.lms.cohort.entity.CohortStatus;
import jakarta.validation.constraints.NotNull;

public record CohortStatusRequest(@NotNull CohortStatus status) {
}