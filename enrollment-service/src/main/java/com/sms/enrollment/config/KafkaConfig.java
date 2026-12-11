package com.sms.enrollment.config;

import com.sms.enrollment.exception.EnrollmentNotFoundException;
import com.sms.enrollment.messaging.InvalidEventException;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("app.kafka.enabled")
public class KafkaConfig {

    @Bean
    public KafkaAdmin.NewTopics enrollmentTopics(
            @Value("${app.kafka.topics.enrollment-events}") String events,
            @Value("${app.kafka.topics.enrollment-status-events}") String statusEvents) {
        return new KafkaAdmin.NewTopics(topic(events), topic(statusEvents), topic(statusEvents + ".DLT"));
    }

    private static NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    /** A failing message is retried 3 times, then parked on "topic.DLT" so the partition keeps moving. */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafka) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafka,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition()));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000, 3));
        handler.addNotRetryableExceptions(InvalidEventException.class, EnrollmentNotFoundException.class);
        return handler;
    }
}
