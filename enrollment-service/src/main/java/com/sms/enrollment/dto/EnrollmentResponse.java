package com.sms.enrollment.dto;

import com.sms.enrollment.entity.EnrollmentStatus;

import java.time.LocalDate;

public record EnrollmentResponse(
        Long enrollmentId,
        Long studentId,
        Long courseId,
        LocalDate enrollmentDate,
        EnrollmentStatus status) {
}
