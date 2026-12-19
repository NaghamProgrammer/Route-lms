package com.route.lms.report.controller;

import com.route.lms.report.dto.CohortReportResponse;
import com.route.lms.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reports")
@RequiredArgsConstructor
@Tag(name = "Admin")
public class AdminReportController {

    private final ReportService reportService;

    @Operation(summary = "Cohort report from the database view (ADMIN only)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/cohorts")
    public List<CohortReportResponse> cohorts(@RequestParam(defaultValue = "0") long minEnrollments) {
        return reportService.cohortReport(minEnrollments);
    }
}