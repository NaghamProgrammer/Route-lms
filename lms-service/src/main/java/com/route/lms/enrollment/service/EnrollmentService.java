package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.exception.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntryResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmedEvent;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.enrollment.repository.LessonProgressRepository;
import com.route.lms.security.AuthUser;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private static final int MAX_PAGE_SIZE = 50;

    private final EnrollmentRepository enrollmentRepository;
    private final CohortRepository cohortRepository;
    private final UserRepository userRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final ApplicationEventPublisher eventPublisher;

    // The four rules are checked in the order the spec gives, and the first failure stops everything
    @Transactional
    public EnrollmentResponse enroll(Long cohortId, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));

        // Rule 1: the cohort is open
        if (cohort.getStatus() != CohortStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_NOT_OPEN", "This cohort is not open for enrollment");
        }
        // Rule 2: not already enrolled
        if (enrollmentRepository.existsByStudentIdAndCohortId(currentUser.id(), cohortId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ENROLLED", "You are already enrolled in this cohort");
        }
        // Rule 3: prerequisite passed
        Course prerequisite = cohort.getCourse().getPrerequisite();
        if (prerequisite != null && !enrollmentRepository.existsByStudent_IdAndStatusAndCohort_Course_Id(
                currentUser.id(), EnrollmentStatus.PASSED, prerequisite.getId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "PREREQUISITE_NOT_MET",
                    "You must pass '" + prerequisite.getTitle() + "' before enrolling in this course");
        }
        // Rule 4: a seat is free
        if (enrollmentRepository.countByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE) >= cohort.getCapacity()) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_FULL", "This cohort has no free seats");
        }

        User student = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCohort(cohort);
        Enrollment saved = enrollmentRepository.save(enrollment);

        // Observer pattern: this service never calls the listener directly
        eventPublisher.publishEvent(new EnrollmentConfirmedEvent(saved.getId(), student.getId(),
                student.getFullName(), cohort.getId(), cohort.getName(), cohort.getCourse().getTitle()));
        log.info("Enrollment created: id={} student={} cohort={}", saved.getId(), student.getId(), cohortId);
        return EnrollmentResponse.of(saved, 0);
    }

    @Transactional
    public EnrollmentResponse withdraw(Long enrollmentId, AuthUser currentUser) {
        Enrollment enrollment = findOwned(enrollmentId, currentUser);
        if (enrollment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_COMPLETED",
                    "You cannot withdraw from a completed cohort");
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "ENROLLMENT_NOT_ACTIVE", "This enrollment is not active");
        }
        enrollment.setStatus(EnrollmentStatus.WITHDRAWN);
        Enrollment saved = enrollmentRepository.save(enrollment);
        log.info("Enrollment withdrawn: id={} student={}", enrollmentId, currentUser.id());
        return EnrollmentResponse.of(saved, progressOf(saved));
    }

    // Three queries in total, however many enrollments the student has (no N+1)
    @Transactional(readOnly = true)
    public List<EnrollmentResponse> myEnrollments(AuthUser currentUser) {
        List<Enrollment> enrollments = enrollmentRepository.findAllByStudentIdWithCohort(currentUser.id());
        if (enrollments.isEmpty()) {
            return List.of();
        }
        Set<Long> enrollmentIds = enrollments.stream().map(Enrollment::getId).collect(Collectors.toSet());
        Set<Long> courseIds = enrollments.stream()
                .map(e -> e.getCohort().getCourse().getId()).collect(Collectors.toSet());

        Map<Long, Long> completedByEnrollment = toCountMap(
                lessonProgressRepository.countGroupedByEnrollmentIds(enrollmentIds));
        Map<Long, Long> lessonsByCourse = toCountMap(lessonRepository.countGroupedByCourseIds(courseIds));

        return enrollments.stream()
                .map(e -> EnrollmentResponse.of(e, ProgressCalculator.percent(
                        completedByEnrollment.getOrDefault(e.getId(), 0L),
                        lessonsByCourse.getOrDefault(e.getCohort().getCourse().getId(), 0L))))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<RosterEntryResponse> roster(Long cohortId, int page, int size, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        boolean isAdmin = currentUser.role() == Role.ADMIN;
        boolean isCourseInstructor = cohort.getCourse().getInstructor().getId().equals(currentUser.id());
        if (!isAdmin && !isCourseInstructor) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_COURSE_INSTRUCTOR",
                    "Only an admin or the course's instructor can see the roster");
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("student.fullName").ascending().and(Sort.by("id").ascending()));
        return PageResponse.from(enrollmentRepository
                .findByCohortIdAndStatusNot(cohortId, EnrollmentStatus.WITHDRAWN, pageable)
                .map(RosterEntryResponse::from));
    }

    // ---------- helpers ----------

    private Enrollment findOwned(Long enrollmentId, AuthUser currentUser) {
        Enrollment enrollment = enrollmentRepository.findWithCohortById(enrollmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ENROLLMENT_NOT_FOUND",
                        "Enrollment not found"));
        if (!enrollment.getStudent().getId().equals(currentUser.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLMENT_OWNER", "This is not your enrollment");
        }
        return enrollment;
    }

    private int progressOf(Enrollment enrollment) {
        long completed = lessonProgressRepository.countByEnrollmentId(enrollment.getId());
        long total = lessonRepository.countByCourseId(enrollment.getCohort().getCourse().getId());
        return ProgressCalculator.percent(completed, total);
    }

    private Map<Long, Long> toCountMap(List<Object[]> rows) {
        return rows.stream().collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
    }
}