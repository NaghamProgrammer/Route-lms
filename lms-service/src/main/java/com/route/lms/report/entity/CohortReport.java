package com.route.lms.report.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;

@Entity
@Immutable
@Table(name = "cohort_report_view")
@Getter
@NoArgsConstructor
public class CohortReport {

    @Id
    @Column(name = "cohort_id")
    private Long cohortId;

    @Column(name = "course_title")
    private String courseTitle;

    @Column(name = "cohort_name")
    private String cohortName;

    @Column(name = "enrolled_count")
    private Long enrolledCount;

    @Column(name = "passed_count")
    private Long passedCount;

    @Column(name = "average_final_grade")
    private BigDecimal averageFinalGrade;
}