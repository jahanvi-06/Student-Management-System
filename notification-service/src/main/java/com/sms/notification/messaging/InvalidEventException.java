package com.sms.notification.messaging;

/** The message can never be processed, so retrying is pointless: it goes straight to the dead-letter topic. */
public class InvalidEventException extends RuntimeException {

    public InvalidEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
