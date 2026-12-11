package com.sms.course;

import org.springframework.boot.SpringApplication;

/**
 * Runs the service with the "test" profile (in-memory H2) so you can try the API without MySQL:
 * {@code mvnw -pl course-service spring-boot:test-run}
 */
public class TestCourseApplication {

    public static void main(String[] args) {
        SpringApplication.from(CourseApplication::main)
                .withAdditionalProfiles("test")
                .run(args);
    }
}
