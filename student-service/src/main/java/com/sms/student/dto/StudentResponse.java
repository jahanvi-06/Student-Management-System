package com.sms.student.dto;

import java.time.Instant;

public record StudentResponse(
        Long studentId,
        String name,
        String email,
        String phone,
        String department,
        Integer year,
        Instant createdAt,
        Instant updatedAt) {
}
