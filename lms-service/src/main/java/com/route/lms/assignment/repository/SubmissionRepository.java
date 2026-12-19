package com.route.lms.assignment.repository;

import com.route.lms.assignment.entity.Submission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    @Query("select s from Submission s join fetch s.assignment a join fetch a.cohort c "
            + "join fetch c.course co join fetch co.instructor join fetch s.student where s.id = :id")
    Optional<Submission> findWithDetailsById(@Param("id") Long id);

    @EntityGraph(attributePaths = "student")
    List<Submission> findByAssignmentIdOrderBySubmittedAtAsc(Long assignmentId);

    // One query for the whole cohort: who scored what on which assignment
    @Query("select new com.route.lms.assignment.repository.SubmissionScoreRow("
            + "s.student.id, s.assignment.id, s.finalScore) "
            + "from Submission s where s.assignment.cohort.id = :cohortId")
    List<SubmissionScoreRow> findScoreRowsByCohortId(@Param("cohortId") Long cohortId);
}