package com.sms.notification.service;

import com.sms.notification.dto.NotificationResponse;
import com.sms.notification.entity.Notification;
import com.sms.notification.event.EnrollmentCreatedEvent;
import com.sms.notification.exception.NotificationNotFoundException;
import com.sms.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    /** Creates the confirmation unless this event already produced one. Delivery (email/SMS) is only logged. */
    @Transactional
    public void createEnrollmentConfirmation(EnrollmentCreatedEvent event) {
        if (notifications.existsByEventId(event.eventId())) {
            log.info("Notification for event {} already exists", event.eventId());
            return;
        }
        String message = "Enrollment %d confirmed: student %d is enrolled in course %d."
                .formatted(event.enrollmentId(), event.studentId(), event.courseId());
        notifications.save(new Notification(event.eventId(), event.enrollmentId(), event.studentId(),
                event.courseId(), message));
        log.info("Notification created: {}", message);
    }

    public List<NotificationResponse> getNotifications(Long studentId) {
        List<Notification> found = studentId == null
                ? notifications.findAll(Sort.by("notificationId"))
                : notifications.findByStudentIdOrderByNotificationId(studentId);
        return found.stream().map(NotificationResponse::of).toList();
    }

    public NotificationResponse getNotification(Long id) {
        return notifications.findById(id).map(NotificationResponse::of)
                .orElseThrow(() -> new NotificationNotFoundException(id));
    }
}
