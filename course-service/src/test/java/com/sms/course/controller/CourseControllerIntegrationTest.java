package com.sms.course.controller;

import com.jayway.jsonpath.JsonPath;
import com.sms.course.repository.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CourseControllerIntegrationTest {

    private static final String ALGORITHMS = """
            {"courseName":"Algorithms","courseCode":"CS201","description":"Design and analysis","credits":4}
            """;
    private static final String DATABASES = """
            {"courseName":"Databases","courseCode":"CS305","credits":3}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseRepository courseRepository;

    @BeforeEach
    void cleanDatabase() {
        courseRepository.deleteAll();
    }

    private ResultActions postCourse(String json) throws Exception {
        return mockMvc.perform(post("/courses").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions putCourse(long id, String json) throws Exception {
        return mockMvc.perform(put("/courses/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createCourse(String json) throws Exception {
        String body = postCourse(json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.courseId")).longValue();
    }

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        postCourse(ALGORITHMS)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/courses/\\d+$")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.courseName").value("Algorithms"))
                .andExpect(jsonPath("$.data.courseCode").value("CS201"))
                .andExpect(jsonPath("$.data.description").value("Design and analysis"))
                .andExpect(jsonPath("$.data.credits").value(4));
    }

    @Test
    void createTrimsUppercasesCodeAndAllowsNoDescription() throws Exception {
        postCourse("""
                {"courseName":"  Physics  ","courseCode":" ph-101 ","description":"   ","credits":1}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.courseName").value("Physics"))
                .andExpect(jsonPath("$.data.courseCode").value("PH-101"))
                .andExpect(jsonPath("$.data.description").isEmpty());
    }

    @Test
    void createWithMissingFieldsReturns400() throws Exception {
        postCourse("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.courseName").value("Course name is required"))
                .andExpect(jsonPath("$.fieldErrors.courseCode").value("Course code is required"))
                .andExpect(jsonPath("$.fieldErrors.credits").value("Credits is required"))
                .andExpect(jsonPath("$.fieldErrors.description").doesNotExist());
    }

    @Test
    void createWithInvalidFieldsReturns400() throws Exception {
        postCourse("""
                {"courseName":" A ","courseCode":"CS 1!","description":"%s","credits":11}
                """.formatted("x".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.courseName").value("Course name must be between 2 and 150 characters"))
                .andExpect(jsonPath("$.fieldErrors.courseCode").value("Course code must be 2 to 20 letters, digits or hyphens"))
                .andExpect(jsonPath("$.fieldErrors.description").value("Description must be at most 1000 characters"))
                .andExpect(jsonPath("$.fieldErrors.credits").value("Credits must be between 1 and 10"));
    }

    @Test
    void fractionalCreditsReturn400() throws Exception {
        postCourse(DATABASES.replace("\"credits\":3", "\"credits\":3.7"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateCodeIgnoringCaseReturns409() throws Exception {
        createCourse(ALGORITHMS);
        postCourse(ALGORITHMS.replace("CS201", "cs201"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A course with code 'CS201' already exists"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        postCourse("{\"courseName\": ").andExpect(status().isBadRequest());
    }

    @Test
    void wrongContentTypeReturns415() throws Exception {
        mockMvc.perform(post("/courses").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void getAllReturnsCoursesOrderedById() throws Exception {
        long first = createCourse(ALGORITHMS);
        long second = createCourse(DATABASES);
        mockMvc.perform(get("/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].courseId").value(first))
                .andExpect(jsonPath("$.data[1].courseId").value(second));
    }

    @Test
    void getByIdReturnsCourse() throws Exception {
        long id = createCourse(DATABASES);
        mockMvc.perform(get("/courses/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseCode").value("CS305"));
    }

    @Test
    void getUnknownIdReturns404() throws Exception {
        mockMvc.perform(get("/courses/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Course not found with id 999999"));
    }

    @Test
    void getNonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/courses/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void updateReplacesAllFieldsAndPersists() throws Exception {
        long id = createCourse(ALGORITHMS);
        putCourse(id, """
                {"courseName":"Advanced Algorithms","courseCode":"CS401","credits":5}
                """)
                .andExpect(status().isOk());
        mockMvc.perform(get("/courses/{id}", id))
                .andExpect(jsonPath("$.data.courseName").value("Advanced Algorithms"))
                .andExpect(jsonPath("$.data.courseCode").value("CS401"))
                .andExpect(jsonPath("$.data.description").isEmpty())
                .andExpect(jsonPath("$.data.credits").value(5));
    }

    @Test
    void updateKeepingOwnCodeIsAllowed() throws Exception {
        long id = createCourse(ALGORITHMS);
        putCourse(id, ALGORITHMS).andExpect(status().isOk());
    }

    @Test
    void updateToAnotherCoursesCodeReturns409() throws Exception {
        createCourse(ALGORITHMS);
        long id = createCourse(DATABASES);
        putCourse(id, DATABASES.replace("CS305", "CS201")).andExpect(status().isConflict());
    }

    @Test
    void updateUnknownIdReturns404() throws Exception {
        putCourse(424242, ALGORITHMS).andExpect(status().isNotFound());
    }

    @Test
    void updateWithInvalidBodyReturns400() throws Exception {
        long id = createCourse(ALGORITHMS);
        putCourse(id, ALGORITHMS.replace("\"credits\":4", "\"credits\":0")).andExpect(status().isBadRequest());
    }

    @Test
    void deleteRemovesCourse() throws Exception {
        long id = createCourse(ALGORITHMS);
        mockMvc.perform(delete("/courses/{id}", id)).andExpect(status().isOk());
        mockMvc.perform(get("/courses/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void deleteUnknownIdReturns404() throws Exception {
        mockMvc.perform(delete("/courses/{id}", 31337)).andExpect(status().isNotFound());
    }
}
