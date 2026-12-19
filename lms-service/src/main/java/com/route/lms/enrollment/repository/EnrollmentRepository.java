package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCohortId(Long studentId, Long cohortId);

    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    // Has this student passed any cohort of the given course?
    boolean existsByStudent_IdAndStatusAndCohort_Course_Id(Long studentId, EnrollmentStatus status, Long courseId);

    @Query("select e from Enrollment e join fetch e.cohort c join fetch c.course where e.id = :id")
    Optional<Enrollment> findWithCohortById(@Param("id") Long id);

    @Query("select e from Enrollment e join fetch e.cohort c join fetch c.course "
            + "where e.student.id = :studentId order by e.enrolledAt desc")
    List<Enrollment> findAllByStudentIdWithCohort(@Param("studentId") Long studentId);

    @EntityGraph(attributePaths = "student")
    Page<Enrollment> findByCohortIdAndStatusNot(Long cohortId, EnrollmentStatus status, Pageable pageable);

    boolean existsByStudentIdAndCohortIdAndStatus(Long studentId, Long cohortId, EnrollmentStatus status);

    boolean existsByStudentIdAndCohortIdAndStatusNot(Long studentId, Long cohortId, EnrollmentStatus status);
}