package com.sms.enrollment;

import com.sms.enrollment.entity.Enrollment;
import com.sms.enrollment.entity.EnrollmentStatus;
import com.sms.enrollment.entity.OutboxEvent;
import com.sms.enrollment.repository.EnrollmentRepository;
import com.sms.enrollment.repository.OutboxEventRepository;
import com.sms.enrollment.repository.ProcessedEventRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "app.kafka.enabled=true",
        "app.kafka.outbox-poll-ms=200",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.datasource.url=jdbc:h2:mem:enrollment_kafka;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = {"enrollment-events", "enrollment-status-events",
        "enrollment-status-events.DLT"})
class EnrollmentKafkaTest {

    private static final String STATUS_TOPIC = "enrollment-status-events";

    @Autowired
    private EmbeddedKafkaBroker broker;
    @Autowired
    private KafkaTemplate<Object, Object> kafka;
    @Autowired
    private EnrollmentRepository enrollments;
    @Autowired
    private OutboxEventRepository outbox;
    @Autowired
    private ProcessedEventRepository processed;

    private static String result(String eventId, long enrollmentId, String status) {
        return "{\"eventId\":\"%s\",\"enrollmentId\":%d,\"status\":\"%s\"}".formatted(eventId, enrollmentId, status);
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.sleep(100);
        }
        assertTrue(condition.getAsBoolean(), "condition not met in time");
    }

    private EnrollmentStatus statusOf(Enrollment enrollment) {
        return enrollments.findById(enrollment.getEnrollmentId()).orElseThrow().getStatus();
    }

    private ConsumerRecord<String, String> readOne(String topic) {
        var props = KafkaTestUtils.consumerProps(broker, "test-" + topic, true);
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, topic);
            return KafkaTestUtils.getSingleRecord(consumer, topic, Duration.ofSeconds(20));
        }
    }

    @Test
    void relayPublishesOutboxRowsAndMarksThem() throws Exception {
        OutboxEvent row = outbox.save(new OutboxEvent("enrollment-events", "7", "{\"eventId\":\"e1\"}"));

        ConsumerRecord<String, String> record = readOne("enrollment-events");

        assertEquals("7", record.key());
        assertEquals("{\"eventId\":\"e1\"}", record.value());
        await(() -> outbox.findTop100ByPublishedAtIsNullOrderById().isEmpty());
        assertEquals("enrollment-events", row.getTopic());
    }

    @Test
    void statusEventUpdatesPendingEnrollmentOnceAndNeverOverridesLaterChanges() throws Exception {
        Enrollment first = enrollments.save(new Enrollment(1L, 1L));
        Enrollment cancelled = new Enrollment(2L, 1L);
        cancelled.changeStatus(EnrollmentStatus.CANCELLED);
        enrollments.save(cancelled);

        kafka.send(STATUS_TOPIC, "k", result("r1", first.getEnrollmentId(), "CONFIRMED"));
        await(() -> statusOf(first) == EnrollmentStatus.CONFIRMED);

        // same event id again, then a late result for a cancelled enrollment (same key, so processed in order)
        kafka.send(STATUS_TOPIC, "k", result("r1", first.getEnrollmentId(), "REJECTED"));
        kafka.send(STATUS_TOPIC, "k", result("r2", cancelled.getEnrollmentId(), "CONFIRMED"));
        await(() -> processed.existsById("r2"));

        assertEquals(EnrollmentStatus.CONFIRMED, statusOf(first));
        assertEquals(EnrollmentStatus.CANCELLED, statusOf(cancelled));
    }

    @Test
    void unreadableMessageGoesToDeadLetterTopic() {
        kafka.send(STATUS_TOPIC, "bad", "not json");

        assertEquals("not json", readOne(STATUS_TOPIC + ".DLT").value());
    }
}
