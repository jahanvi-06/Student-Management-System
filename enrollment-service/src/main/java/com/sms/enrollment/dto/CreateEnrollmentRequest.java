package com.sms.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateEnrollmentRequest(

        @NotNull(message = "Student id is required")
        @Positive(message = "Student id must be a positive number")
        Long studentId,

        @NotNull(message = "Course id is required")
        @Positive(message = "Course id must be a positive number")
        Long courseId) {
}
