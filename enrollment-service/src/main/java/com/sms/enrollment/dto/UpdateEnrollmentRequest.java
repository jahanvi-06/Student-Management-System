package com.sms.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Only the status can change. To move a student to another course, cancel and create a new enrollment. */
public record UpdateEnrollmentRequest(

        @NotNull(message = "Status is required")
        @Pattern(regexp = "PENDING|CONFIRMED|REJECTED|CANCELLED",
                message = "Status must be PENDING, CONFIRMED, REJECTED or CANCELLED")
        String status) {
}
