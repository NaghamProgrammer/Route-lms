package com.route.lms.cohort.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.assignment.repository.SubmissionScoreRow;
import com.route.lms.assignment.service.GradeCalculator;
import com.route.lms.assignment.service.GradeCalculator.AssignmentResult;
import com.route.lms.certificate.entity.Certificate;
import com.route.lms.certificate.event.CertificateIssuedEvent;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.certificate.service.CertificateCodeGenerator;
import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.ApiException;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CohortClosingService {

    private static final BigDecimal PASS_MARK = new BigDecimal("60");

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final CertificateRepository certificateRepository;
    private final CertificateCodeGenerator codeGenerator;
    private final ApplicationEventPublisher eventPublisher;

    // One transaction: if anything below throws, every change is rolled back
    // and, because the listeners run AFTER_COMMIT, no event is processed either
    @Transactional
    public CloseCohortResponse close(Long cohortId) {
        Cohort cohort = cohortRepository.findWithCourseById(cohortId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "COHORT_NOT_IN_PROGRESS",
                    "Only a cohort that is IN_PROGRESS can be closed");
        }

        List<Enrollment> activeEnrollments =
                enrollmentRepository.findByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE);
        List<Assignment> assignments = assignmentRepository.findByCohortIdOrderByDueAtAsc(cohortId);

        // studentId -> (assignmentId -> finalScore). Ungraded submissions are left out, so they count as 0
        Map<Long, Map<Long, BigDecimal>> scoresByStudent = submissionRepository.findScoreRowsByCohortId(cohortId)
                .stream()
                .filter(row -> row.finalScore() != null)
                .collect(Collectors.groupingBy(SubmissionScoreRow::studentId,
                        Collectors.toMap(SubmissionScoreRow::assignmentId, SubmissionScoreRow::finalScore)));

        int passed = 0;
        int failed = 0;
        for (Enrollment enrollment : activeEnrollments) {
            Map<Long, BigDecimal> studentScores =
                    scoresByStudent.getOrDefault(enrollment.getStudent().getId(), Map.of());
            List<AssignmentResult> results = assignments.stream()
                    .map(a -> new AssignmentResult(a.getMaxScore(), studentScores.get(a.getId())))
                    .toList();
            BigDecimal grade = GradeCalculator.calculate(results);

            enrollment.setFinalGrade(grade);
            if (grade.compareTo(PASS_MARK) >= 0) {
                enrollment.setStatus(EnrollmentStatus.PASSED);
                passed++;
                issueCertificate(enrollment, cohort, grade);
            } else {
                enrollment.setStatus(EnrollmentStatus.FAILED);
                failed++;
            }
        }
        enrollmentRepository.saveAll(activeEnrollments);

        cohort.setStatus(CohortStatus.COMPLETED);
        cohortRepository.save(cohort);

        log.info("Cohort closed: id={} enrollments={} passed={} failed={}",
                cohortId, activeEnrollments.size(), passed, failed);
        return new CloseCohortResponse(cohortId, CohortStatus.COMPLETED, activeEnrollments.size(),
                passed, failed, passed);
    }

    private void issueCertificate(Enrollment enrollment, Cohort cohort, BigDecimal grade) {
        // Builder pattern (Lombok @Builder on Certificate)
        Certificate certificate = Certificate.builder()
                .enrollment(enrollment)
                .verificationCode(codeGenerator.generateUnique())
                .finalGrade(grade)
                .build();
        Certificate saved = certificateRepository.save(certificate);

        eventPublisher.publishEvent(new CertificateIssuedEvent(
                saved.getId(), enrollment.getId(), enrollment.getStudent().getId(),
                enrollment.getStudent().getFullName(), cohort.getCourse().getTitle(),
                saved.getVerificationCode(), grade));
    }
}