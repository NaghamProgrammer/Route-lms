package com.route.lms.cohort.dto;

import com.route.lms.cohort.entity.CohortStatus;

public record CloseCohortResponse(Long cohortId, CohortStatus status, int totalEnrollments, int passed,
                                  int failed, int certificatesIssued) {
}