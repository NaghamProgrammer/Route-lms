package com.route.lms.enrollment.controller;

import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.dto.LessonProgressResponse;
import com.route.lms.enrollment.service.EnrollmentService;
import com.route.lms.enrollment.service.LessonProgressService;
import com.route.lms.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
@Tag(name = "Enrollments")
@PreAuthorize("hasRole('STUDENT')")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final LessonProgressService lessonProgressService;

    @Operation(summary = "My enrollments with progress percentage")
    @GetMapping("/me")
    public List<EnrollmentResponse> myEnrollments(@AuthenticationPrincipal AuthUser user) {
        return enrollmentService.myEnrollments(user);
    }

    @Operation(summary = "Withdraw from a cohort (the enrolled student only)")
    @DeleteMapping("/{id}")
    public EnrollmentResponse withdraw(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return enrollmentService.withdraw(id, user);
    }

    @Operation(summary = "Mark a lesson as completed (idempotent)")
    @PostMapping("/{id}/lessons/{lessonId}/complete")
    public LessonProgressResponse completeLesson(@PathVariable Long id, @PathVariable Long lessonId,
                                                 @AuthenticationPrincipal AuthUser user) {
        return lessonProgressService.complete(id, lessonId, user);
    }
}