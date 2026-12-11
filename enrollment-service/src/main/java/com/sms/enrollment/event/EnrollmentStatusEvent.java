package com.sms.enrollment.event;

import java.time.Instant;

/** Consumed from enrollment-status-events: the result of processing an enrollment (CONFIRMED or REJECTED). */
public record EnrollmentStatusEvent(
        String eventId,
        Long enrollmentId,
        String status,
        String reason,
        Instant occurredAt) {
}
