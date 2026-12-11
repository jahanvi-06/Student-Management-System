package com.sms.enrollment.controller;

import com.sms.enrollment.dto.ApiResponse;
import com.sms.enrollment.dto.CreateEnrollmentRequest;
import com.sms.enrollment.dto.EnrollmentResponse;
import com.sms.enrollment.dto.UpdateEnrollmentRequest;
import com.sms.enrollment.entity.EnrollmentStatus;
import com.sms.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EnrollmentResponse>> createEnrollment(
            @Valid @RequestBody CreateEnrollmentRequest request) {
        EnrollmentResponse created = enrollmentService.createEnrollment(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.enrollmentId()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.of("Enrollment created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<EnrollmentResponse>>> getEnrollments(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long courseId) {
        List<EnrollmentResponse> enrollments = enrollmentService.getEnrollments(studentId, courseId);
        return ResponseEntity.ok(ApiResponse.of("Found " + enrollments.size() + " enrollment(s)", enrollments));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> getEnrollmentById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of("Enrollment retrieved successfully",
                enrollmentService.getEnrollmentById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> updateEnrollment(
            @PathVariable Long id, @Valid @RequestBody UpdateEnrollmentRequest request) {
        return ResponseEntity.ok(ApiResponse.of("Enrollment updated successfully",
                enrollmentService.updateStatus(id, EnrollmentStatus.valueOf(request.status()))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> cancelEnrollment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of("Enrollment cancelled successfully",
                enrollmentService.cancelEnrollment(id)));
    }
}
