package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.Tag;

import java.time.LocalDateTime;
import java.util.List;

public record CourseSummaryResponse(
        Long id,
        String title,
        CourseLevel level,
        String instructorName,
        List<String> tags,
        LocalDateTime createdAt) {

    public static CourseSummaryResponse from(Course c) {
        return new CourseSummaryResponse(c.getId(), c.getTitle(), c.getLevel(),
                c.getInstructor().getFullName(),
                c.getTags().stream().map(Tag::getName).sorted().toList(),
                c.getCreatedAt());
    }
}