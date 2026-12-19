package com.route.lms.assignment.controller;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.service.AssignmentService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cohorts/{cohortId}/assignments")
@RequiredArgsConstructor
@Tag(name = "Assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    @Operation(summary = "Create an assignment (the course's instructor only)")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PostMapping
    public ResponseEntity<AssignmentResponse> create(@PathVariable Long cohortId,
                                                     @Valid @RequestBody AssignmentRequest request,
                                                     @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.create(cohortId, request, user));
    }

    @Operation(summary = "List a cohort's assignments (enrolled students, its instructor, ADMIN)")
    @GetMapping
    public List<AssignmentResponse> list(@PathVariable Long cohortId, @AuthenticationPrincipal AuthUser user) {
        return assignmentService.listForCohort(cohortId, user);
    }
}