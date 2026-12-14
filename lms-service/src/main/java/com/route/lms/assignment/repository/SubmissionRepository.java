package com.route.lms.assignment.repository;

import com.route.lms.assignment.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
}