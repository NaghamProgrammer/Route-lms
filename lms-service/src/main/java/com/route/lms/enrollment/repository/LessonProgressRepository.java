package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {
}