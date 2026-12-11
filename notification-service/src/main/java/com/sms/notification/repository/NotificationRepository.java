package com.sms.notification.repository;

import com.sms.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventId(String eventId);

    List<Notification> findByStudentIdOrderByNotificationId(Long studentId);
}
