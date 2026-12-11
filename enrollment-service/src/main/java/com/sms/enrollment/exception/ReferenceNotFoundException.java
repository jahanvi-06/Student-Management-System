package com.sms.enrollment.exception;

/** The request names a student or course that does not exist. */
public class ReferenceNotFoundException extends RuntimeException {

    public ReferenceNotFoundException(String resourceName, Long id) {
        super(resourceName + " not found with id " + id);
    }
}
