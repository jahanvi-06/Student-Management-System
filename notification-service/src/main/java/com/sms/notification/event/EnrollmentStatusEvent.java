package com.sms.notification.event;

import java.time.Instant;

/** Published to enrollment-status-events: the result of processing an enrollment. */
public record EnrollmentStatusEvent(
        String eventId,
        Long enrollmentId,
        String status,
        String reason,
        Instant occurredAt) {
}
