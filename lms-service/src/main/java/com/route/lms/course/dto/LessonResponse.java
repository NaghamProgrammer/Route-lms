package com.route.lms.course.dto;

import com.route.lms.course.entity.Lesson;

import java.io.Serializable;

public record LessonResponse(Long id, String title, String content, Integer orderIndex,
                             Integer durationMinutes) implements Serializable {

    public static LessonResponse from(Lesson lesson) {
        return new LessonResponse(lesson.getId(), lesson.getTitle(), lesson.getContent(),
                lesson.getOrderIndex(), lesson.getDurationMinutes());
    }
}