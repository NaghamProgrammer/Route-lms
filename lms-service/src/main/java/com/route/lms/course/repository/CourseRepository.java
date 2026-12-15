package com.route.lms.course.repository;

import com.route.lms.course.entity.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    boolean existsByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCaseAndIdNot(String title, Long id);

    // The N+1 fix: one query loads the course with instructor, tags and lessons
    @EntityGraph(attributePaths = {"instructor", "tags", "lessons"})
    @Query("select c from Course c where c.id = :id")
    Optional<Course> findDetailsById(@Param("id") Long id);
}