package com.route.lms.assignment.dto;

import jakarta.validation.constraints.NotBlank;

public record SubmissionRequest(@NotBlank String content) {
}