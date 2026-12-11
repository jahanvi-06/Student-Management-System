package com.sms.notification.dto;

import com.sms.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long notificationId,
        Long enrollmentId,
        Long studentId,
        Long courseId,
        String message,
        Instant createdAt) {

    public static NotificationResponse of(Notification n) {
        return new NotificationResponse(n.getNotificationId(), n.getEnrollmentId(), n.getStudentId(),
                n.getCourseId(), n.getMessage(), n.getCreatedAt());
    }
}
