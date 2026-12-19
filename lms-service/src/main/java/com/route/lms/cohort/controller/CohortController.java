package com.route.lms.cohort.controller;

import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.dto.LeaderboardEntryResponse;
import com.route.lms.cohort.service.CohortService;
import com.route.lms.cohort.service.LeaderboardService;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.service.EnrollmentService;
import com.route.lms.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cohorts")
@RequiredArgsConstructor
@Tag(name = "Cohorts")
public class CohortController {

    private final CohortService cohortService;
    private final EnrollmentService enrollmentService;
    private final LeaderboardService leaderboardService;

    @Operation(summary = "List OPEN cohorts, optionally for one course")
    @GetMapping
    public List<CohortResponse> listOpen(@RequestParam(required = false) Long courseId) {
        return cohortService.listOpen(courseId);
    }

    @Operation(summary = "Enroll the logged-in student in a cohort (STUDENT only)")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/{id}/enrollments")
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentService.enroll(id, user));
    }

    @Operation(summary = "Top 10 students by final grade (the cohort's students and its instructor)")
    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR')")
    @GetMapping("/{id}/leaderboard")
    public List<LeaderboardEntryResponse> leaderboard(@PathVariable Long id,
                                                      @AuthenticationPrincipal AuthUser user) {
        return leaderboardService.top(id, user);
    }
}