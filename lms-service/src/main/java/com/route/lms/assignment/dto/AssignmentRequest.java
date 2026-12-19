package com.route.lms.assignment.dto;

import com.route.lms.assignment.entity.LatePolicy;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AssignmentRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String description,
        @NotNull @Min(1) @Max(999) Integer maxScore,
        @NotNull LocalDateTime dueAt,
        @NotNull LatePolicy latePolicy,
        @Min(0) @Max(50) Integer penaltyPercent) {
}