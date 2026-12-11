package com.sms.course.dto;

public record CourseResponse(
        Long courseId,
        String courseName,
        String courseCode,
        String description,
        Integer credits) {
}
