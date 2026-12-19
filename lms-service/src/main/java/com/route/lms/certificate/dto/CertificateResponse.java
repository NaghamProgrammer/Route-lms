package com.route.lms.certificate.dto;

import com.route.lms.certificate.entity.Certificate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CertificateResponse(Long id, String verificationCode, String courseTitle, String cohortName,
                                  BigDecimal finalGrade, LocalDateTime issuedAt) {

    public static CertificateResponse from(Certificate c) {
        return new CertificateResponse(c.getId(), c.getVerificationCode(),
                c.getEnrollment().getCohort().getCourse().getTitle(),
                c.getEnrollment().getCohort().getName(),
                c.getFinalGrade(), c.getIssuedAt());
    }
}