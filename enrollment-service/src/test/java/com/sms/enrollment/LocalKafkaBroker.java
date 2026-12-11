package com.sms.enrollment;

import org.apache.kafka.common.Uuid;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A single-node development Kafka on localhost:9092 for machines without Docker. Topics, messages and consumer
 * offsets are kept in {@code ~/.sms-local-kafka}, so the broker can restart under running services. Delete that
 * folder to start empty. Run with:
 * {@code mvnw -pl enrollment-service test-compile spring-boot:test-run
 * -Dspring-boot.run.main-class=com.sms.enrollment.LocalKafkaBroker}
 */
public class LocalKafkaBroker {

    public static void main(String[] args) throws IOException {
        // outside the project, so cloud-synced project folders do not lock Kafka's files
        Path dir = Files.createDirectories(Path.of(System.getProperty("user.home"), ".sms-local-kafka"));
        Path data = dir.resolve("data");
        Path config = Files.writeString(dir.resolve("server.properties"), """
                process.roles=broker,controller
                node.id=1
                controller.quorum.voters=1@localhost:9093
                listeners=PLAINTEXT://127.0.0.1:9092,CONTROLLER://127.0.0.1:9093
                advertised.listeners=PLAINTEXT://localhost:9092
                controller.listener.names=CONTROLLER
                listener.security.protocol.map=PLAINTEXT:PLAINTEXT,CONTROLLER:PLAINTEXT
                log.dirs=%s
                offsets.topic.replication.factor=1
                transaction.state.log.replication.factor=1
                transaction.state.log.min.isr=1
                group.initial.rebalance.delay.ms=0
                auto.create.topics.enable=false
                """.formatted(data.toString().replace(File.separatorChar, '/')));

        if (Files.notExists(data.resolve("meta.properties"))) {
            kafka.tools.StorageTool.execute(
                    new String[]{"format", "-t", Uuid.randomUuid().toString(), "-c", config.toString()}, System.out);
        }
        kafka.Kafka.main(new String[]{config.toString()});
    }
}
