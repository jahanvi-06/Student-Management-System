package com.sms.notification.controller;

import com.sms.notification.dto.ApiResponse;
import com.sms.notification.dto.NotificationResponse;
import com.sms.notification.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only: notifications are created from Kafka events, never over HTTP. */
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<List<NotificationResponse>> getNotifications(@RequestParam(required = false) Long studentId) {
        List<NotificationResponse> found = notificationService.getNotifications(studentId);
        return ApiResponse.of("Found " + found.size() + " notification(s)", found);
    }

    @GetMapping("/{id}")
    public ApiResponse<NotificationResponse> getNotification(@PathVariable Long id) {
        return ApiResponse.of("Notification retrieved successfully", notificationService.getNotification(id));
    }
}
