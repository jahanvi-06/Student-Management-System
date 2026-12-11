package com.sms.course.exception;

public class DuplicateCourseCodeException extends RuntimeException {

    public DuplicateCourseCodeException(String courseCode) {
        super("A course with code '" + courseCode + "' already exists");
    }
}
