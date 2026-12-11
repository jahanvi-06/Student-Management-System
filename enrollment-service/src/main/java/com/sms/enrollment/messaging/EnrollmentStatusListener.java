package com.sms.enrollment.messaging;

import com.sms.enrollment.event.EnrollmentStatusEvent;
import com.sms.enrollment.service.EnrollmentService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnBooleanProperty("app.kafka.enabled")
public class EnrollmentStatusListener {

    private final EnrollmentService enrollmentService;
    private final JsonMapper jsonMapper;

    public EnrollmentStatusListener(EnrollmentService enrollmentService, JsonMapper jsonMapper) {
        this.enrollmentService = enrollmentService;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "${app.kafka.topics.enrollment-status-events}")
    public void onStatusEvent(String message) {
        enrollmentService.applyProcessingResult(parse(message));
    }

    private EnrollmentStatusEvent parse(String message) {
        EnrollmentStatusEvent event;
        try {
            event = jsonMapper.readValue(message, EnrollmentStatusEvent.class);
        } catch (JacksonException ex) {
            throw new InvalidEventException("Status event is not valid JSON", ex);
        }
        if (event == null || event.eventId() == null || event.enrollmentId() == null
                || !("CONFIRMED".equals(event.status()) || "REJECTED".equals(event.status()))) {
            throw new InvalidEventException("Status event is missing fields or has an unknown status", null);
        }
        return event;
    }
}
