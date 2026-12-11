package com.sms.enrollment.exception;

public class DuplicateEnrollmentException extends RuntimeException {

    public DuplicateEnrollmentException(Long studentId, Long courseId) {
        super("Student " + studentId + " already has an active enrollment in course " + courseId);
    }
}
