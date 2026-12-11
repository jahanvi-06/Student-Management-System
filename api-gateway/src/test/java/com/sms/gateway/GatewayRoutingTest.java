package com.sms.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** One stub stands in for every service except notification, which points at a closed port. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.cloud.gateway.server.webflux.httpclient.response-timeout=1s")
class GatewayRoutingTest {

    private static final HttpServer STUB = startStub();

    /** Echoes what it received. Paths ending in /slow answer too late; /missing answers 404. */
    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().toString();
                if (path.endsWith("/slow")) {
                    try {
                        Thread.sleep(2500);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
                byte[] body = (exchange.getRequestMethod() + " " + path + " prefix="
                        + exchange.getRequestHeaders().getFirst("X-Forwarded-Prefix"))
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(path.endsWith("/missing") ? 404 : 200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void serviceUrls(DynamicPropertyRegistry registry) throws IOException {
        String stub = "http://127.0.0.1:" + STUB.getAddress().getPort();
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        registry.add("STUDENT_SERVICE_URL", () -> stub);
        registry.add("COURSE_SERVICE_URL", () -> stub);
        registry.add("ENROLLMENT_SERVICE_URL", () -> stub);
        registry.add("NOTIFICATION_SERVICE_URL", () -> "http://127.0.0.1:" + closedPort);
    }

    @AfterAll
    static void stopStub() {
        STUB.stop(0);
    }

    @Value("${local.server.port}")
    private int port;

    private WebTestClient client;

    @BeforeEach
    void createClient() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(15)).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"students", "courses", "enrollments"})
    void routesAndStripsTheApiPrefix(String resource) {
        client.get().uri("/api/" + resource + "/5?x=1").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("GET /" + resource + "/5?x=1 prefix=/api");
    }

    @Test
    void serviceErrorsPassThroughUnchanged() {
        client.delete().uri("/api/students/missing").exchange()
                .expectStatus().isNotFound()
                .expectBody(String.class).isEqualTo("DELETE /students/missing prefix=/api");
    }

    @Test
    void unknownPathReturnsJson404() {
        client.get().uri("/api/unknown").exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.message").isEqualTo("No route for GET /api/unknown");
    }

    @Test
    void unreachableServiceReturnsJson503() {
        client.get().uri("/api/notifications").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.message").isEqualTo("notification-service is unavailable, please try again later")
                .jsonPath("$.path").isEqualTo("/api/notifications");
    }

    @Test
    void slowServiceReturnsJson504() {
        client.get().uri("/api/courses/slow").exchange()
                .expectStatus().isEqualTo(504)
                .expectBody().jsonPath("$.message").isEqualTo("course-service did not respond in time");
    }
}
