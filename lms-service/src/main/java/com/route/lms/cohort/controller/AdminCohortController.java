package com.route.lms.cohort.controller;

import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.dto.CohortStatusRequest;
import com.route.lms.cohort.service.CohortClosingService;
import com.route.lms.cohort.service.CohortService;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.enrollment.dto.RosterEntryResponse;
import com.route.lms.enrollment.service.EnrollmentService;
import com.route.lms.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/cohorts")
@RequiredArgsConstructor
@Tag(name = "Admin")
public class AdminCohortController {

    private final CohortService cohortService;
    private final CohortClosingService cohortClosingService;
    private final EnrollmentService enrollmentService;

    @Operation(summary = "Open a cohort for a published course (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CohortResponse> open(@Valid @RequestBody CohortRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cohortService.open(request));
    }

    @Operation(summary = "Change a cohort's status (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/status")
    public CohortResponse changeStatus(@PathVariable Long id, @Valid @RequestBody CohortStatusRequest request) {
        return cohortService.changeStatus(id, request.status());
    }

    @Operation(summary = "Close a cohort: final grades, pass/fail and certificates (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/close")
    public CloseCohortResponse close(@PathVariable Long id) {
        return cohortClosingService.close(id);
    }

    @Operation(summary = "Cohort roster, paginated (ADMIN or the course's instructor)")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @GetMapping("/{id}/enrollments")
    public PageResponse<RosterEntryResponse> roster(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @AuthenticationPrincipal AuthUser user) {
        return enrollmentService.roster(id, page, size, user);
    }
}