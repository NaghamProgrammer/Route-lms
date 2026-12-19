package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.LeaderboardEntryResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.ApiException;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.security.AuthUser;
import com.route.lms.user.entity.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private static final int TOP = 10;

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> top(Long cohortId, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));

        boolean isCourseInstructor = currentUser.role() == Role.INSTRUCTOR
                && cohort.getCourse().getInstructor().getId().equals(currentUser.id());
        boolean isCohortStudent = currentUser.role() == Role.STUDENT
                && enrollmentRepository.existsByStudentIdAndCohortIdAndStatusNot(
                currentUser.id(), cohortId, EnrollmentStatus.WITHDRAWN);
        if (!isCourseInstructor && !isCohortStudent) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ALLOWED",
                    "Only the cohort's students and its instructor can see the leaderboard");
        }

        // Sorted in Java with a Comparator, not in SQL: grade descending, then name ascending
        Comparator<Enrollment> ranking = Comparator
                .comparing(Enrollment::getFinalGrade, Comparator.<BigDecimal>reverseOrder())
                .thenComparing(e -> e.getStudent().getFullName(), String.CASE_INSENSITIVE_ORDER);

        List<Enrollment> top = enrollmentRepository.findByCohortIdAndFinalGradeIsNotNull(cohortId).stream()
                .sorted(ranking)
                .limit(TOP)
                .toList();

        return IntStream.range(0, top.size())
                .mapToObj(i -> LeaderboardEntryResponse.of(i + 1, top.get(i)))
                .toList();
    }
}