package com.sms.enrollment;

import org.springframework.boot.SpringApplication;

/**
 * Runs the service with the "test" profile (in-memory H2) so you can try the API without MySQL:
 * {@code mvnw -pl enrollment-service spring-boot:test-run}
 */
public class TestEnrollmentApplication {

    public static void main(String[] args) {
        SpringApplication.from(EnrollmentApplication::main)
                .withAdditionalProfiles("test")
                .run(args);
    }
}
