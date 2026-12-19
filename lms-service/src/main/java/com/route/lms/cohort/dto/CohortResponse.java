package com.route.lms.cohort.dto;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;

import java.time.LocalDate;

public record CohortResponse(Long id, Long courseId, String courseTitle, String name,
                             LocalDate startDate, LocalDate endDate, Integer capacity,
                             CohortStatus status) {

    public static CohortResponse from(Cohort c) {
        return new CohortResponse(c.getId(), c.getCourse().getId(), c.getCourse().getTitle(), c.getName(),
                c.getStartDate(), c.getEndDate(), c.getCapacity(), c.getStatus());
    }
}