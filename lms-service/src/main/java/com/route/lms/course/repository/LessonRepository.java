package com.route.lms.course.repository;

import com.route.lms.course.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    long countByCourseId(Long courseId);

    // One query for many courses: rows of [courseId, lessonCount]
    @Query("select l.course.id, count(l) from Lesson l where l.course.id in :ids group by l.course.id")
    List<Object[]> countGroupedByCourseIds(@Param("ids") Collection<Long> ids);
}