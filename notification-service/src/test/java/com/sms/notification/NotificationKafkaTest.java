package com.sms.notification;

import com.sms.notification.repository.NotificationRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = {"enrollment-events", "enrollment-status-events", "enrollment-events.DLT"})
class NotificationKafkaTest {

    @Autowired
    private EmbeddedKafkaBroker broker;
    @Autowired
    private KafkaTemplate<Object, Object> kafka;
    @Autowired
    private NotificationRepository notifications;
    @Autowired
    private MockMvc mockMvc;

    /** Reads a topic from the beginning until it holds at least {@code count} records. */
    private List<ConsumerRecord<String, String>> read(String topic, int count) {
        var props = KafkaTestUtils.consumerProps(broker, "test-" + topic + System.nanoTime(), true);
        List<ConsumerRecord<String, String>> records = new ArrayList<>();
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, topic);
            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (records.size() < count && System.nanoTime() < deadline) {
                consumer.poll(Duration.ofMillis(200)).forEach(records::add);
            }
        }
        assertTrue(records.size() >= count, "expected " + count + " record(s) on " + topic);
        return records;
    }

    @Test
    void duplicateEventCreatesOneNotificationAndRepeatsTheSameResult() throws Exception {
        String event = "{\"eventId\":\"e1\",\"enrollmentId\":5,\"studentId\":7,\"courseId\":9,"
                + "\"occurredAt\":\"2026-01-01T00:00:00Z\"}";
        kafka.send("enrollment-events", "7", event);
        kafka.send("enrollment-events", "7", event);

        var results = read("enrollment-status-events", 2);

        for (var result : results) {
            assertTrue(result.value().contains("\"eventId\":\"result-e1\""), result.value());
            assertTrue(result.value().contains("\"status\":\"CONFIRMED\""), result.value());
        }
        assertEquals(1, notifications.count());
        mockMvc.perform(get("/notifications?studentId=7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].message")
                        .value("Enrollment 5 confirmed: student 7 is enrolled in course 9."));
        mockMvc.perform(get("/notifications/999999")).andExpect(status().isNotFound());
    }

    @Test
    void incompleteEventGoesToDeadLetterTopic() {
        kafka.send("enrollment-events", "1", "{\"eventId\":\"broken\"}");

        assertEquals("{\"eventId\":\"broken\"}", read("enrollment-events.DLT", 1).get(0).value());
    }
}
