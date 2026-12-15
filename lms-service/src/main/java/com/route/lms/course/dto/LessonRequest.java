package com.route.lms.course.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LessonRequest(
        @NotBlank @Size(max = 200)
        String title,

        @NotBlank
        String content,

        @NotNull @Min(1)
        Integer orderIndex,

        @NotNull @Min(1)
        Integer durationMinutes) {
}