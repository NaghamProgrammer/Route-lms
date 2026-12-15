package com.route.lms.course.dto;

import com.route.lms.course.entity.CourseLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CourseRequest(
        @NotBlank @Size(min = 3, max = 150)
        String title,

        @NotBlank
        String description,

        @NotNull
        CourseLevel level,

        Long prerequisiteId,

        @Size(max = 10)
        List<@NotBlank @Size(max = 50) String> tags,

        Long instructorId) {
}