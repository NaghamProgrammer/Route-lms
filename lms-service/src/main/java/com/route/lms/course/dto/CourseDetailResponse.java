package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Tag;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

public record CourseDetailResponse(
        Long id,
        String title,
        String description,
        CourseLevel level,
        CourseStatus status,
        Long instructorId,
        String instructorName,
        List<String> tags,
        List<LessonResponse> lessons,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) implements Serializable {

    // Must be called inside a transaction: it reads lazy associations
    public static CourseDetailResponse from(Course c) {
        return new CourseDetailResponse(
                c.getId(), c.getTitle(), c.getDescription(), c.getLevel(), c.getStatus(),
                c.getInstructor().getId(), c.getInstructor().getFullName(),
                c.getTags().stream().map(Tag::getName).sorted().toList(),
                c.getLessons().stream().map(LessonResponse::from).toList(),
                c.getCreatedAt(), c.getUpdatedAt());
    }
}