package com.sms.notification.event;

import java.time.Instant;

/** Local copy of the contract: consumed from enrollment-events. */
public record EnrollmentCreatedEvent(
        String eventId,
        Long enrollmentId,
        Long studentId,
        Long courseId,
        Instant occurredAt) {
}
