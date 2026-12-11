package com.sms.course.mapper;

import com.sms.course.dto.CourseRequest;
import com.sms.course.dto.CourseResponse;
import com.sms.course.entity.Course;

import java.util.Locale;

public final class CourseMapper {

    private CourseMapper() {
    }

    public static Course toEntity(CourseRequest request) {
        return new Course(
                request.courseName(),
                normalizeCode(request.courseCode()),
                request.description(),
                request.credits());
    }

    public static void updateEntity(Course course, CourseRequest request) {
        course.setCourseName(request.courseName());
        course.setCourseCode(normalizeCode(request.courseCode()));
        course.setDescription(request.description());
        course.setCredits(request.credits());
    }

    public static CourseResponse toResponse(Course course) {
        return new CourseResponse(
                course.getCourseId(),
                course.getCourseName(),
                course.getCourseCode(),
                course.getDescription(),
                course.getCredits());
    }

    /** Course codes are stored upper-case so uniqueness is case-insensitive. */
    public static String normalizeCode(String courseCode) {
        return courseCode.toUpperCase(Locale.ROOT);
    }
}
