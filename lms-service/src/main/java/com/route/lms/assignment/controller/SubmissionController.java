package com.route.lms.assignment.controller;

import com.route.lms.assignment.dto.GradeRequest;
import com.route.lms.assignment.dto.SubmissionRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.service.SubmissionService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Submissions")
public class SubmissionController {

    private final SubmissionService submissionService;

    @Operation(summary = "Submit an assignment (STUDENT with an active enrollment)")
    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/assignments/{assignmentId}/submissions")
    public ResponseEntity<SubmissionResponse> submit(@PathVariable Long assignmentId,
                                                     @Valid @RequestBody SubmissionRequest request,
                                                     @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(submissionService.submit(assignmentId, request, user));
    }

    @Operation(summary = "List an assignment's submissions (its instructor or ADMIN)")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @GetMapping("/assignments/{assignmentId}/submissions")
    public List<SubmissionResponse> list(@PathVariable Long assignmentId, @AuthenticationPrincipal AuthUser user) {
        return submissionService.listForAssignment(assignmentId, user);
    }

    @Operation(summary = "Grade a submission (the course's instructor only)")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PutMapping("/submissions/{id}/grade")
    public SubmissionResponse grade(@PathVariable Long id, @Valid @RequestBody GradeRequest request,
                                    @AuthenticationPrincipal AuthUser user) {
        return submissionService.grade(id, request, user);
    }

    @Operation(summary = "View a submission (its author, the course's instructor or ADMIN)")
    @GetMapping("/submissions/{id}")
    public SubmissionResponse view(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return submissionService.view(id, user);
    }
}