package com.route.lms.enrollment.event;

public record EnrollmentConfirmedEvent(Long enrollmentId, Long studentId, String studentName,
                                       Long cohortId, String cohortName, String courseTitle) {
}