package com.sms.enrollment;

import com.jayway.jsonpath.JsonPath;
import com.sms.enrollment.repository.EnrollmentRepository;
import com.sms.enrollment.repository.OutboxEventRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real REST clients against a stub standing in for the Student and Course services.
 * Id 404 does not exist there and id 500 makes the stub fail.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnrollmentIntegrationTest {

    private static final HttpServer STUB = startStub();

    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                int code = path.matches("/(students|courses)/\\d+") ? 200 : 400;
                if (path.endsWith("/404")) {
                    code = 404;
                } else if (path.endsWith("/500")) {
                    code = 500;
                }
                exchange.sendResponseHeaders(code, -1);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void serviceUrls(DynamicPropertyRegistry registry) {
        String url = "http://127.0.0.1:" + STUB.getAddress().getPort();
        registry.add("app.services.student-service-url", () -> url);
        registry.add("app.services.course-service-url", () -> url);
    }

    @AfterAll
    static void stopStub() {
        STUB.stop(0);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private OutboxEventRepository outbox;

    @BeforeEach
    void cleanDatabase() {
        enrollmentRepository.deleteAll();
        outbox.deleteAll();
    }

    private ResultActions enroll(String json) throws Exception {
        return mockMvc.perform(post("/enrollments").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions enroll(long studentId, long courseId) throws Exception {
        return enroll("{\"studentId\":%d,\"courseId\":%d}".formatted(studentId, courseId));
    }

    private long enrolledId(long studentId, long courseId) throws Exception {
        String body = enroll(studentId, courseId).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.enrollmentId")).longValue();
    }

    private ResultActions setStatus(long id, String newStatus) throws Exception {
        return mockMvc.perform(put("/enrollments/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"%s\"}".formatted(newStatus)));
    }


    @Test
    void createsPendingEnrollmentDatedTodayAndQueuesAnEvent() throws Exception {
        enroll(1, 2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.studentId").value(1))
                .andExpect(jsonPath("$.data.courseId").value(2))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.enrollmentDate").value(LocalDate.now(ZoneOffset.UTC).toString()));
        assertEquals(1, outbox.count());
    }

    @Test
    void invalidRequestsReturn400() throws Exception {
        enroll("{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.studentId").value("Student id is required"))
                .andExpect(jsonPath("$.fieldErrors.courseId").value("Course id is required"));
        enroll(0, -1).andExpect(status().isBadRequest());
        enroll("{\"studentId\":1.5,\"courseId\":1}").andExpect(status().isBadRequest());
        mockMvc.perform(get("/enrollments?studentId=abc")).andExpect(status().isBadRequest());
    }

    @Test
    void unknownStudentOrCourseReturns422AndStoresNothing() throws Exception {
        enroll(404, 1).andExpect(status().is(422))
                .andExpect(jsonPath("$.message").value("Student not found with id 404"));
        enroll(1, 404).andExpect(status().is(422))
                .andExpect(jsonPath("$.message").value("Course not found with id 404"));
        assertEquals(0, enrollmentRepository.count());
        assertEquals(0, outbox.count());
    }

    @Test
    void failingDependencyReturns503AndStoresNothing() throws Exception {
        enroll(500, 1).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Student service is unavailable, please try again later"));
        enroll(1, 500).andExpect(status().isServiceUnavailable());
        assertEquals(0, enrollmentRepository.count());
        assertEquals(0, outbox.count());
    }

    @Test
    void secondActiveEnrollmentReturns409ButIsAllowedAfterCancelling() throws Exception {
        long id = enrolledId(1, 2);
        enroll(1, 2).andExpect(status().isConflict());
        mockMvc.perform(delete("/enrollments/{id}", id)).andExpect(status().isOk());
        enroll(1, 2).andExpect(status().isCreated());
    }

    @Test
    void viewsAndFiltersEnrollments() throws Exception {
        long id = enrolledId(1, 2);
        enrolledId(1, 3);
        enrolledId(4, 2);
        mockMvc.perform(get("/enrollments")).andExpect(jsonPath("$.data.length()").value(3));
        mockMvc.perform(get("/enrollments?studentId=1")).andExpect(jsonPath("$.data.length()").value(2));
        mockMvc.perform(get("/enrollments?courseId=2")).andExpect(jsonPath("$.data.length()").value(2));
        mockMvc.perform(get("/enrollments?studentId=1&courseId=2"))
                .andExpect(jsonPath("$.data[0].enrollmentId").value(id));
        mockMvc.perform(get("/enrollments/{id}", id)).andExpect(status().isOk());
        mockMvc.perform(get("/enrollments/999999")).andExpect(status().isNotFound());
    }

    @Test
    void confirmThenCancelKeepsTheRecord() throws Exception {
        long id = enrolledId(1, 2);
        setStatus(id, "CONFIRMED").andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        mockMvc.perform(delete("/enrollments/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        assertEquals(1, enrollmentRepository.count());
    }

    @Test
    void disallowedStatusChangesReturn409() throws Exception {
        long id = enrolledId(1, 2);
        setStatus(id, "PENDING").andExpect(status().isConflict());
        setStatus(id, "REJECTED").andExpect(status().isOk());
        setStatus(id, "CONFIRMED").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot change enrollment status from REJECTED to CONFIRMED"));
        mockMvc.perform(delete("/enrollments/{id}", id)).andExpect(status().isConflict());
    }

    @Test
    void badStatusAndUnknownIdOnUpdate() throws Exception {
        long id = enrolledId(1, 2);
        setStatus(id, "DONE").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.status").exists());
        setStatus(999999, "CONFIRMED").andExpect(status().isNotFound());
        mockMvc.perform(delete("/enrollments/999999")).andExpect(status().isNotFound());
    }
}
