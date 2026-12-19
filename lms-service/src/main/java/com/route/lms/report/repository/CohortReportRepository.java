package com.route.lms.report.repository;

import com.route.lms.report.entity.CohortReport;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CohortReportRepository extends Repository<CohortReport, Long> {

    // Named parameter, never string concatenation. Cohorts without a grade yet are listed last
    @Query("select r from CohortReport r where r.enrolledCount >= :minEnrollments "
            + "order by r.averageFinalGrade desc nulls last, r.cohortName asc")
    List<CohortReport> findWithMinEnrollments(@Param("minEnrollments") long minEnrollments);
}