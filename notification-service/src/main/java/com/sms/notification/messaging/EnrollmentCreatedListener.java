package com.sms.notification.messaging;

import com.sms.notification.event.EnrollmentCreatedEvent;
import com.sms.notification.event.EnrollmentStatusEvent;
import com.sms.notification.service.NotificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnBooleanProperty("app.kafka.enabled")
public class EnrollmentCreatedListener {

    private final NotificationService notificationService;
    private final KafkaTemplate<Object, Object> kafka;
    private final JsonMapper jsonMapper;
    private final String statusTopic;

    public EnrollmentCreatedListener(NotificationService notificationService, KafkaTemplate<Object, Object> kafka,
                                     JsonMapper jsonMapper,
                                     @Value("${app.kafka.topics.enrollment-status-events}") String statusTopic) {
        this.notificationService = notificationService;
        this.kafka = kafka;
        this.jsonMapper = jsonMapper;
        this.statusTopic = statusTopic;
    }

    /**
     * Saves the notification, then reports the result. The offset is committed only after both succeed. If the
     * report fails, the event is redelivered: the notification is not duplicated and the report is sent again with
     * the same eventId.
     */
    @KafkaListener(topics = "${app.kafka.topics.enrollment-events}")
    public void onEnrollmentCreated(String message)
            throws ExecutionException, InterruptedException, TimeoutException {
        EnrollmentCreatedEvent event = parse(message);
        notificationService.createEnrollmentConfirmation(event);

        EnrollmentStatusEvent result = new EnrollmentStatusEvent("result-" + event.eventId(),
                event.enrollmentId(), "CONFIRMED", null, Instant.now());
        kafka.send(statusTopic, String.valueOf(event.studentId()), jsonMapper.writeValueAsString(result))
                .get(10, TimeUnit.SECONDS);
    }

    private EnrollmentCreatedEvent parse(String message) {
        EnrollmentCreatedEvent event;
        try {
            event = jsonMapper.readValue(message, EnrollmentCreatedEvent.class);
        } catch (JacksonException ex) {
            throw new InvalidEventException("Enrollment event is not valid JSON", ex);
        }
        if (event == null || event.eventId() == null || event.enrollmentId() == null
                || event.studentId() == null || event.courseId() == null) {
            throw new InvalidEventException("Enrollment event is missing fields", null);
        }
        return event;
    }
}
