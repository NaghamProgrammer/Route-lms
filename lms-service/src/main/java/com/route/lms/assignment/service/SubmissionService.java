package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.GradeRequest;
import com.route.lms.assignment.dto.SubmissionRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;
import com.route.lms.assignment.policy.LatePolicyFactory;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.exception.ApiException;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.security.AuthUser;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import com.route.lms.assignment.event.SubmissionGradedEvent;
import org.springframework.context.ApplicationEventPublisher;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final LatePolicyFactory latePolicyFactory;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public SubmissionResponse submit(Long assignmentId, SubmissionRequest request, AuthUser currentUser) {
        Assignment assignment = findAssignment(assignmentId);
        Long cohortId = assignment.getCohort().getId();

        if (!enrollmentRepository.existsByStudentIdAndCohortIdAndStatus(
                currentUser.id(), cohortId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                    "You need an active enrollment in this cohort to submit");
        }
        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, currentUser.id())) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_SUBMITTED",
                    "You have already submitted this assignment");
        }

        // Strategy pattern: no if/switch on the policy here, the strategy decides
        boolean late = latePolicyFactory.forPolicy(assignment.getLatePolicy())
                .evaluateLateness(assignment, LocalDateTime.now());

        User student = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setContent(request.content().trim());
        submission.setLate(late);
        Submission saved = submissionRepository.save(submission);
        log.info("Submission created: id={} assignment={} student={} late={}",
                saved.getId(), assignmentId, currentUser.id(), late);
        return SubmissionResponse.from(saved);
    }

    @Transactional
    public SubmissionResponse grade(Long submissionId, GradeRequest request, AuthUser currentUser) {
        Submission submission = submissionRepository.findWithDetailsById(submissionId)
                .orElseThrow(this::submissionNotFound);
        Assignment assignment = submission.getAssignment();

        if (!isCourseInstructor(assignment, currentUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_COURSE_INSTRUCTOR",
                    "Only the course's instructor can grade submissions");
        }
        if (assignment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_COMPLETED",
                    "Grades are final once the cohort is completed");
        }
        BigDecimal score = request.score().setScale(2, RoundingMode.HALF_UP);
        if (score.compareTo(BigDecimal.valueOf(assignment.getMaxScore())) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SCORE_OUT_OF_RANGE",
                    "score must be between 0 and " + assignment.getMaxScore());
        }

        submission.setScore(score);
        submission.setFinalScore(latePolicyFactory.forPolicy(assignment.getLatePolicy())
                .finalScore(score, submission.isLate(), assignment));
        submission.setFeedback(request.feedback().trim());
        submission.setStatus(SubmissionStatus.GRADED);
        Submission saved = submissionRepository.save(submission);
        eventPublisher.publishEvent(new SubmissionGradedEvent(saved.getId(), submission.getStudent().getId(),
                assignment.getTitle(), saved.getFinalScore()));
        log.info("Submission graded: id={} by user={}", submissionId, currentUser.id());
        return SubmissionResponse.from(saved);
    }

    // Anyone who may not see it gets 404, not 403, so they cannot learn that it exists
    @Transactional(readOnly = true)
    public SubmissionResponse view(Long submissionId, AuthUser currentUser) {
        Submission submission = submissionRepository.findWithDetailsById(submissionId)
                .orElseThrow(this::submissionNotFound);
        boolean isAuthor = submission.getStudent().getId().equals(currentUser.id());
        boolean isInstructor = isCourseInstructor(submission.getAssignment(), currentUser);
        boolean isAdmin = currentUser.role() == Role.ADMIN;
        if (!isAuthor && !isInstructor && !isAdmin) {
            throw submissionNotFound();
        }
        return SubmissionResponse.from(submission);
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> listForAssignment(Long assignmentId, AuthUser currentUser) {
        Assignment assignment = findAssignment(assignmentId);
        if (currentUser.role() != Role.ADMIN && !isCourseInstructor(assignment, currentUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_COURSE_INSTRUCTOR",
                    "Only an admin or the course's instructor can list submissions");
        }
        return submissionRepository.findByAssignmentIdOrderBySubmittedAtAsc(assignmentId).stream()
                .map(SubmissionResponse::from)
                .toList();
    }

    private Assignment findAssignment(Long assignmentId) {
        return assignmentRepository.findWithCohortById(assignmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ASSIGNMENT_NOT_FOUND",
                        "Assignment not found"));
    }

    private boolean isCourseInstructor(Assignment assignment, AuthUser user) {
        return assignment.getCohort().getCourse().getInstructor().getId().equals(user.id());
    }

    private ApiException submissionNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "SUBMISSION_NOT_FOUND", "Submission not found");
    }
}