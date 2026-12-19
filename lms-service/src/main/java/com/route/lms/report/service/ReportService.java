package com.route.lms.report.service;

import com.route.lms.common.exception.ApiException;
import com.route.lms.report.dto.CohortReportResponse;
import com.route.lms.report.repository.CohortReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final CohortReportRepository cohortReportRepository;

    @Transactional(readOnly = true)
    public List<CohortReportResponse> cohortReport(long minEnrollments) {
        if (minEnrollments < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                    "minEnrollments must be 0 or more");
        }
        return cohortReportRepository.findWithMinEnrollments(minEnrollments).stream()
                .map(CohortReportResponse::from)
                .toList();
    }
}