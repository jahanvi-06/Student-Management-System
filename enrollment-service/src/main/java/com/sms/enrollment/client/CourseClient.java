package com.sms.enrollment.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CourseClient {

    private final RestClient courseServiceClient;

    public CourseClient(RestClient courseServiceClient) {
        this.courseServiceClient = courseServiceClient;
    }

    public void requireExists(Long courseId) {
        RemoteResource.requireExists(courseServiceClient, "/courses/{id}", "Course", courseId);
    }
}
