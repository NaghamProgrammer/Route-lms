package com.route.lms.enrollment.dto;

import java.time.LocalDateTime;

public record LessonProgressResponse(Long id, Long enrollmentId, Long lessonId, LocalDateTime completedAt,
                                     int progressPercent) {
}