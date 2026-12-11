package com.sms.student.mapper;

import com.sms.student.dto.StudentRequest;
import com.sms.student.dto.StudentResponse;
import com.sms.student.entity.Student;

import java.util.Locale;

public final class StudentMapper {

    private StudentMapper() {
    }

    public static Student toEntity(StudentRequest request) {
        return new Student(
                request.name().trim(),
                normalizeEmail(request.email()),
                request.phone().trim(),
                request.department().trim(),
                request.year());
    }

    public static void updateEntity(Student student, StudentRequest request) {
        student.setName(request.name().trim());
        student.setEmail(normalizeEmail(request.email()));
        student.setPhone(request.phone().trim());
        student.setDepartment(request.department().trim());
        student.setYear(request.year());
    }

    public static StudentResponse toResponse(Student student) {
        return new StudentResponse(
                student.getStudentId(),
                student.getName(),
                student.getEmail(),
                student.getPhone(),
                student.getDepartment(),
                student.getYear(),
                student.getCreatedAt(),
                student.getUpdatedAt());
    }

    /** Emails are stored lower-case so uniqueness is case-insensitive. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
