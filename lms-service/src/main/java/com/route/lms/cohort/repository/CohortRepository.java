package com.route.lms.cohort.repository;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CohortRepository extends JpaRepository<Cohort, Long> {

    @Query("select c from Cohort c join fetch c.course co left join fetch co.prerequisite where c.id = :id")
    Optional<Cohort> findWithCourseById(@Param("id") Long id);

    @EntityGraph(attributePaths = "course")
    List<Cohort> findByStatusOrderByStartDateAsc(CohortStatus status);

    @EntityGraph(attributePaths = "course")
    List<Cohort> findByCourseIdAndStatusOrderByStartDateAsc(Long courseId, CohortStatus status);
}