package com.route.lms.assignment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record GradeRequest(
        @NotNull @DecimalMin("0.00") @Digits(integer = 3, fraction = 2) BigDecimal score,
        @NotBlank String feedback) {
}