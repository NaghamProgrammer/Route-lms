package com.route.lms.report.dto;

import com.route.lms.report.entity.CohortReport;

import java.math.BigDecimal;

public record CohortReportResponse(Long cohortId, String courseTitle, String cohortName, Long enrolledCount,
                                   Long passedCount, BigDecimal averageFinalGrade) {

    public static CohortReportResponse from(CohortReport r) {
        return new CohortReportResponse(r.getCohortId(), r.getCourseTitle(), r.getCohortName(),
                r.getEnrolledCount(), r.getPassedCount(), r.getAverageFinalGrade());
    }
}