package com.sms.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /courses and PUT /courses/{id}. PUT is a full update: every field except description is
 * required, and leaving description out clears it.
 */
public record CourseRequest(

        @NotBlank(message = "Course name is required")
        @Size(min = 2, max = 150, message = "Course name must be between 2 and 150 characters")
        String courseName,

        @NotBlank(message = "Course code is required")
        @Pattern(regexp = "^$|^[A-Za-z0-9-]{2,20}$",
                message = "Course code must be 2 to 20 letters, digits or hyphens")
        String courseCode,

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @NotNull(message = "Credits is required")
        @Min(value = 1, message = "Credits must be between 1 and 10")
        @Max(value = 10, message = "Credits must be between 1 and 10")
        Integer credits) {

    /** Trims before validation runs, so surrounding spaces never count towards the rules. */
    public CourseRequest {
        courseName = courseName == null ? null : courseName.strip();
        courseCode = courseCode == null ? null : courseCode.strip();
        description = description == null || description.isBlank() ? null : description.strip();
    }
}
