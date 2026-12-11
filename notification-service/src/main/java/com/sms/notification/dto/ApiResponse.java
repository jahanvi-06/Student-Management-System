package com.sms.notification.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** Envelope for every successful response. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {

    public static <T> ApiResponse<T> of(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }
}
