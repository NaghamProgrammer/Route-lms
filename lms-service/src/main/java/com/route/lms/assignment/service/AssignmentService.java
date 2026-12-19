package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.policy.LatePolicyFactory;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.ApiException;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LatePolicyFactory latePolicyFactory;

    @Transactional
    public AssignmentResponse create(Long cohortId, AssignmentRequest request, AuthUser currentUser) {
        Cohort cohort = findCohort(cohortId);
        if (!isCourseInstructor(cohort, currentUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_COURSE_INSTRUCTOR",
                    "Only the course's instructor can create assignments");
        }
        if (cohort.getStatus() == CohortStatus.COMPLETED || cohort.getStatus() == CohortStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_CLOSED",
                    "Assignments cannot be added to a completed or cancelled cohort");
        }
        Assignment assignment = new Assignment();
        assignment.setCohort(cohort);
        assignment.setTitle(request.title().trim());
        assignment.setDescription(request.description().trim());
        assignment.setMaxScore(request.maxScore());
        assignment.setDueAt(request.dueAt());
        assignment.setLatePolicy(request.latePolicy());
        assignment.setPenaltyPercent(latePolicyFactory.forPolicy(request.latePolicy())
                .resolvePenaltyPercent(request.penaltyPercent()));
        Assignment saved = assignmentRepository.save(assignment);
        log.info("Assignment created: id={} cohort={} by user={}", saved.getId(), cohortId, currentUser.id());
        return AssignmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> listForCohort(Long cohortId, AuthUser currentUser) {
        Cohort cohort = findCohort(cohortId);
        boolean allowed = switch (currentUser.role()) {
            case ADMIN -> true;
            case INSTRUCTOR -> isCourseInstructor(cohort, currentUser);
            case STUDENT -> enrollmentRepository.existsByStudentIdAndCohortIdAndStatusNot(
                    currentUser.id(), cohortId, EnrollmentStatus.WITHDRAWN);
        };
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ALLOWED",
                    "You do not have access to this cohort's assignments");
        }
        return assignmentRepository.findByCohortIdOrderByDueAtAsc(cohortId).stream()
                .map(AssignmentResponse::from)
                .toList();
    }

    private Cohort findCohort(Long cohortId) {
        return cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
    }

    private boolean isCourseInstructor(Cohort cohort, AuthUser user) {
        return cohort.getCourse().getInstructor().getId().equals(user.id());
    }
}