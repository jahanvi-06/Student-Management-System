package com.sms.enrollment.exception;

import com.sms.enrollment.entity.EnrollmentStatus;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(EnrollmentStatus from, EnrollmentStatus to) {
        super("Cannot change enrollment status from " + from + " to " + to);
    }
}
