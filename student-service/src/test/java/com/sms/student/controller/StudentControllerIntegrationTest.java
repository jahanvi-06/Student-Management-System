package com.sms.student.controller;

import com.jayway.jsonpath.JsonPath;
import com.sms.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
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
class StudentControllerIntegrationTest {

    private static final String ALICE = """
            {"name":"Alice Smith","email":"alice@uni.edu","phone":"+919876543210","department":"Computer Science","year":2}
            """;
    private static final String BOB = """
            {"name":"Bob Jones","email":"bob@uni.edu","phone":"9876543211","department":"Mechanical","year":3}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @BeforeEach
    void cleanDatabase() {
        studentRepository.deleteAll();
    }

    private long createStudent(String json) throws Exception {
        String body = mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.studentId")).longValue();
    }

    @Nested
    class Create {

        @Test
        void returns201WithLocationAndBody() throws Exception {
            mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(ALICE))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", matchesPattern(".*/students/\\d+$")))
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Student created successfully"))
                    .andExpect(jsonPath("$.data.studentId", notNullValue()))
                    .andExpect(jsonPath("$.data.name").value("Alice Smith"))
                    .andExpect(jsonPath("$.data.email").value("alice@uni.edu"))
                    .andExpect(jsonPath("$.data.phone").value("+919876543210"))
                    .andExpect(jsonPath("$.data.department").value("Computer Science"))
                    .andExpect(jsonPath("$.data.year").value(2))
                    .andExpect(jsonPath("$.data.createdAt", notNullValue()));
        }

        @Test
        void trimsFieldsAndLowercasesEmail() throws Exception {
            String json = """
                    {"name":"  Carol  ","email":"Carol@UNI.edu","phone":"9876543212","department":" Physics ","year":1}
                    """;
            mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.name").value("Carol"))
                    .andExpect(jsonPath("$.data.email").value("carol@uni.edu"))
                    .andExpect(jsonPath("$.data.department").value("Physics"));
        }

        @Test
        void invalidFieldsReturn400WithFieldErrors() throws Exception {
            String json = """
                    {"name":"","email":"not-an-email","phone":"12ab","department":"","year":9}
                    """;
            mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("Validation failed"))
                    .andExpect(jsonPath("$.path").value("/students"))
                    .andExpect(jsonPath("$.fieldErrors.name", notNullValue()))
                    .andExpect(jsonPath("$.fieldErrors.email").value("Email must be a valid email address"))
                    .andExpect(jsonPath("$.fieldErrors.phone").value("Phone must be 10 to 15 digits, optionally starting with +"))
                    .andExpect(jsonPath("$.fieldErrors.department").value("Department is required"))
                    .andExpect(jsonPath("$.fieldErrors.year").value("Year must be between 1 and 5"));
        }

        @Test
        void missingFieldsReturn400() throws Exception {
            mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.name").value("Name is required"))
                    .andExpect(jsonPath("$.fieldErrors.email").value("Email is required"))
                    .andExpect(jsonPath("$.fieldErrors.phone").value("Phone is required"))
                    .andExpect(jsonPath("$.fieldErrors.department").value("Department is required"))
                    .andExpect(jsonPath("$.fieldErrors.year").value("Year is required"));
        }

        @Test
        void duplicateEmailIgnoringCaseReturns409() throws Exception {
            createStudent(ALICE);
            mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON)
                            .content(ALICE.replace("alice@uni.edu", "ALICE@Uni.edu")))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("A student with email 'alice@uni.edu' already exists"));
        }

        @Test
        void malformedJsonReturns400() throws Exception {
            mockMvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content("{\"name\": "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
        }

        @Test
        void wrongContentTypeReturns415() throws Exception {
            mockMvc.perform(post("/students").contentType(MediaType.TEXT_PLAIN).content("hello"))
                    .andExpect(status().isUnsupportedMediaType());
        }
    }

    @Nested
    class Read {

        @Test
        void getAllReturnsEveryStudentOrderedById() throws Exception {
            long aliceId = createStudent(ALICE);
            long bobId = createStudent(BOB);
            mockMvc.perform(get("/students"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Found 2 student(s)"))
                    .andExpect(jsonPath("$.data", hasSize(2)))
                    .andExpect(jsonPath("$.data[0].studentId").value(aliceId))
                    .andExpect(jsonPath("$.data[1].studentId").value(bobId));
        }

        @Test
        void getAllOnEmptyDatabaseReturnsEmptyList() throws Exception {
            mockMvc.perform(get("/students"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data", hasSize(0)));
        }

        @Test
        void getByIdReturnsStudent() throws Exception {
            long id = createStudent(BOB);
            mockMvc.perform(get("/students/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.studentId").value(id))
                    .andExpect(jsonPath("$.data.email").value("bob@uni.edu"));
        }

        @Test
        void getUnknownIdReturns404() throws Exception {
            mockMvc.perform(get("/students/{id}", 999_999))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Student not found with id 999999"));
        }

        @Test
        void nonNumericIdReturns400() throws Exception {
            mockMvc.perform(get("/students/abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"));
        }
    }

    @Nested
    class Update {

        @Test
        void updatesAllFields() throws Exception {
            long id = createStudent(ALICE);
            String json = """
                    {"name":"Alice Brown","email":"alice.brown@uni.edu","phone":"9000000001","department":"Mathematics","year":3}
                    """;
            mockMvc.perform(put("/students/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Student updated successfully"))
                    .andExpect(jsonPath("$.data.studentId").value(id))
                    .andExpect(jsonPath("$.data.name").value("Alice Brown"))
                    .andExpect(jsonPath("$.data.email").value("alice.brown@uni.edu"))
                    .andExpect(jsonPath("$.data.phone").value("9000000001"))
                    .andExpect(jsonPath("$.data.department").value("Mathematics"))
                    .andExpect(jsonPath("$.data.year").value(3));

            mockMvc.perform(get("/students/{id}", id))
                    .andExpect(jsonPath("$.data.name").value("Alice Brown"));
        }

        @Test
        void keepingOwnEmailIsAllowed() throws Exception {
            long id = createStudent(ALICE);
            mockMvc.perform(put("/students/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content(ALICE.replace("\"year\":2", "\"year\":4")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.year").value(4));
        }

        @Test
        void takingAnotherStudentsEmailReturns409() throws Exception {
            createStudent(ALICE);
            long bobId = createStudent(BOB);
            mockMvc.perform(put("/students/{id}", bobId).contentType(MediaType.APPLICATION_JSON)
                            .content(BOB.replace("bob@uni.edu", "alice@uni.edu")))
                    .andExpect(status().isConflict());
        }

        @Test
        void unknownIdReturns404() throws Exception {
            mockMvc.perform(put("/students/{id}", 424242).contentType(MediaType.APPLICATION_JSON).content(ALICE))
                    .andExpect(status().isNotFound());
        }

        @Test
        void invalidBodyReturns400() throws Exception {
            long id = createStudent(ALICE);
            mockMvc.perform(put("/students/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content(ALICE.replace("\"year\":2", "\"year\":0")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.year").value("Year must be between 1 and 5"));
        }
    }

    @Nested
    class Delete {

        @Test
        void deletesStudentThenReturns404() throws Exception {
            long id = createStudent(ALICE);
            mockMvc.perform(delete("/students/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Student deleted successfully"))
                    .andExpect(jsonPath("$.data").doesNotExist());

            mockMvc.perform(get("/students/{id}", id)).andExpect(status().isNotFound());
        }

        @Test
        void unknownIdReturns404() throws Exception {
            mockMvc.perform(delete("/students/{id}", 31337))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(delete("/students"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }
}
