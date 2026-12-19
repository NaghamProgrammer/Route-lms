package com.route.lms.certificate.dto;

import com.route.lms.certificate.entity.Certificate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CertificateVerificationResponse(String studentName, String courseTitle, BigDecimal finalGrade,
                                              LocalDateTime issuedAt) {

    public static CertificateVerificationResponse from(Certificate c) {
        return new CertificateVerificationResponse(
                c.getEnrollment().getStudent().getFullName(),
                c.getEnrollment().getCohort().getCourse().getTitle(),
                c.getFinalGrade(), c.getIssuedAt());
    }
}