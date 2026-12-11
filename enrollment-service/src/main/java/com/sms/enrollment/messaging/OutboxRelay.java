package com.sms.enrollment.messaging;

import com.sms.enrollment.entity.OutboxEvent;
import com.sms.enrollment.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Sends outbox rows to Kafka and marks them once the broker acknowledges. If the service stops between the two,
 * the row is sent again with the same eventId, which consumers ignore.
 */
@Component
@ConditionalOnBooleanProperty("app.kafka.enabled")
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository outbox;
    private final KafkaTemplate<Object, Object> kafka;

    public OutboxRelay(OutboxEventRepository outbox, KafkaTemplate<Object, Object> kafka) {
        this.outbox = outbox;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelayString = "${app.kafka.outbox-poll-ms:1000}")
    public void publishPending() {
        for (OutboxEvent event : outbox.findTop100ByPublishedAtIsNullOrderById()) {
            try {
                kafka.send(event.getTopic(), event.getMessageKey(), event.getPayload()).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                // Stop here so events keep their order; the next run retries.
                log.warn("Kafka publish failed, will retry: {}", ex.getMessage());
                return;
            }
            event.markPublished();
            outbox.save(event);
            log.info("Published to {}: {}", event.getTopic(), event.getPayload());
        }
    }
}
