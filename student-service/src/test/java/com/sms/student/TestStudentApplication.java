package com.sms.student;

import org.springframework.boot.SpringApplication;

/**
 * Runs the service with the "test" profile (in-memory H2) so you can try the API without MySQL:
 * {@code mvnw -pl student-service spring-boot:test-run}
 */
public class TestStudentApplication {

    public static void main(String[] args) {
        SpringApplication.from(StudentApplication::main)
                .withAdditionalProfiles("test")
                .run(args);
    }
}
