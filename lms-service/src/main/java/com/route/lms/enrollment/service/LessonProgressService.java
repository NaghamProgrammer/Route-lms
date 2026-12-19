package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.exception.ApiException;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.dto.LessonProgressResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.entity.LessonProgress;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.enrollment.repository.LessonProgressRepository;
import com.route.lms.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LessonProgressService {

    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;

    // Idempotent: completing the same lesson twice returns the same record, with no duplicate
    @Transactional
    public LessonProgressResponse complete(Long enrollmentId, Long lessonId, AuthUser currentUser) {
        Enrollment enrollment = enrollmentRepository.findWithCohortById(enrollmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ENROLLMENT_NOT_FOUND",
                        "Enrollment not found"));
        if (!enrollment.getStudent().getId().equals(currentUser.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLMENT_OWNER", "This is not your enrollment");
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "ENROLLMENT_NOT_ACTIVE", "This enrollment is not active");
        }
        if (enrollment.getCohort().getStatus() != CohortStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_NOT_IN_PROGRESS",
                    "Lessons can only be completed while the cohort is in progress");
        }
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LESSON_NOT_FOUND", "Lesson not found"));
        Long courseId = enrollment.getCohort().getCourse().getId();
        if (!lesson.getCourse().getId().equals(courseId)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "LESSON_NOT_IN_COURSE",
                    "This lesson does not belong to the cohort's course");
        }

        LessonProgress progress = lessonProgressRepository
                .findByEnrollmentIdAndLessonId(enrollmentId, lessonId)
                .orElseGet(() -> {
                    LessonProgress created = new LessonProgress();
                    created.setEnrollment(enrollment);
                    created.setLesson(lesson);
                    LessonProgress saved = lessonProgressRepository.saveAndFlush(created);
                    log.info("Lesson completed: enrollment={} lesson={}", enrollmentId, lessonId);
                    return saved;
                });

        int percent = ProgressCalculator.percent(
                lessonProgressRepository.countByEnrollmentId(enrollmentId),
                lessonRepository.countByCourseId(courseId));
        return new LessonProgressResponse(progress.getId(), enrollmentId, lessonId,
                progress.getCompletedAt(), percent);
    }
}