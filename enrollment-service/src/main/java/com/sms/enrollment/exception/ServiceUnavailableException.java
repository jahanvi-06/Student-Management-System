package com.sms.enrollment.exception;

public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String resourceName, Throwable cause) {
        super(resourceName + " service is unavailable, please try again later", cause);
    }
}
