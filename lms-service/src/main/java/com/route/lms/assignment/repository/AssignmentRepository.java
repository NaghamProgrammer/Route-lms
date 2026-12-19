package com.route.lms.assignment.repository;

import com.route.lms.assignment.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @Query("select a from Assignment a join fetch a.cohort c join fetch c.course co "
            + "join fetch co.instructor where a.id = :id")
    Optional<Assignment> findWithCohortById(@Param("id") Long id);

    List<Assignment> findByCohortIdOrderByDueAtAsc(Long cohortId);
}