package com.route.lms.certificate.event;

import java.math.BigDecimal;

public record CertificateIssuedEvent(Long certificateId, Long enrollmentId, Long studentId, String studentName,
                                     String courseTitle, String verificationCode, BigDecimal finalGrade) {
}