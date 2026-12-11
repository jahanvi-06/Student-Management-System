package com.sms.enrollment.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StudentClient {

    private final RestClient studentServiceClient;

    public StudentClient(RestClient studentServiceClient) {
        this.studentServiceClient = studentServiceClient;
    }

    public void requireExists(Long studentId) {
        RemoteResource.requireExists(studentServiceClient, "/students/{id}", "Student", studentId);
    }
}
