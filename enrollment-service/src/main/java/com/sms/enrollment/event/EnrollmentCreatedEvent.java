package com.sms.enrollment.event;

import java.time.Instant;

/** Published to enrollment-events. Message key = studentId, so one student's events stay in order. */
public record EnrollmentCreatedEvent(
        String eventId,
        Long enrollmentId,
        Long studentId,
        Long courseId,
        Instant occurredAt) {
}
