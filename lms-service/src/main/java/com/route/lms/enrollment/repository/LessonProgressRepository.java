package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    Optional<LessonProgress> findByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);

    long countByEnrollmentId(Long enrollmentId);

    // One query for many enrollments: rows of [enrollmentId, completedCount]
    @Query("select lp.enrollment.id, count(lp) from LessonProgress lp "
            + "where lp.enrollment.id in :ids group by lp.enrollment.id")
    List<Object[]> countGroupedByEnrollmentIds(@Param("ids") Collection<Long> ids);
}