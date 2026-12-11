package com.sms.enrollment.service;

import com.sms.enrollment.client.CourseClient;
import com.sms.enrollment.client.StudentClient;
import com.sms.enrollment.dto.CreateEnrollmentRequest;
import com.sms.enrollment.dto.EnrollmentResponse;
import com.sms.enrollment.entity.Enrollment;
import com.sms.enrollment.entity.EnrollmentStatus;
import com.sms.enrollment.entity.OutboxEvent;
import com.sms.enrollment.entity.ProcessedEvent;
import com.sms.enrollment.event.EnrollmentCreatedEvent;
import com.sms.enrollment.event.EnrollmentStatusEvent;
import com.sms.enrollment.exception.DuplicateEnrollmentException;
import com.sms.enrollment.exception.EnrollmentNotFoundException;
import com.sms.enrollment.exception.InvalidStatusChangeException;
import com.sms.enrollment.mapper.EnrollmentMapper;
import com.sms.enrollment.repository.EnrollmentRepository;
import com.sms.enrollment.repository.OutboxEventRepository;
import com.sms.enrollment.repository.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class EnrollmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentService.class);
    private static final List<EnrollmentStatus> ACTIVE = List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED);

    private final EnrollmentRepository enrollmentRepository;
    private final StudentClient studentClient;
    private final CourseClient courseClient;
    private final OutboxEventRepository outbox;
    private final ProcessedEventRepository processedEvents;
    private final TransactionTemplate transaction;
    private final JsonMapper jsonMapper;
    private final String createdTopic;

    public EnrollmentService(EnrollmentRepository enrollmentRepository, StudentClient studentClient,
                             CourseClient courseClient, OutboxEventRepository outbox,
                             ProcessedEventRepository processedEvents, TransactionTemplate transaction,
                             JsonMapper jsonMapper,
                             @Value("${app.kafka.topics.enrollment-events}") String createdTopic) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentClient = studentClient;
        this.courseClient = courseClient;
        this.outbox = outbox;
        this.processedEvents = processedEvents;
        this.transaction = transaction;
        this.jsonMapper = jsonMapper;
        this.createdTopic = createdTopic;
    }

    /**
     * Deliberately not @Transactional: the two HTTP calls must not hold a database connection while they wait.
     * The enrollment and its outbox event are then saved together in one transaction.
     */
    public EnrollmentResponse createEnrollment(CreateEnrollmentRequest request) {
        studentClient.requireExists(request.studentId());
        courseClient.requireExists(request.courseId());

        if (enrollmentRepository.existsByStudentIdAndCourseIdAndStatusIn(
                request.studentId(), request.courseId(), ACTIVE)) {
            throw new DuplicateEnrollmentException(request.studentId(), request.courseId());
        }
        return transaction.execute(tx -> {
            Enrollment saved = enrollmentRepository.saveAndFlush(
                    new Enrollment(request.studentId(), request.courseId()));
            addToOutbox(saved);
            return EnrollmentMapper.toResponse(saved);
        });
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getEnrollments(Long studentId, Long courseId) {
        return enrollmentRepository.search(studentId, courseId).stream()
                .map(EnrollmentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollmentById(Long id) {
        return EnrollmentMapper.toResponse(findOrThrow(id));
    }

    @Transactional
    public EnrollmentResponse updateStatus(Long id, EnrollmentStatus newStatus) {
        Enrollment enrollment = findOrThrow(id);
        if (!enrollment.getStatus().canChangeTo(newStatus)) {
            throw new InvalidStatusChangeException(enrollment.getStatus(), newStatus);
        }
        enrollment.changeStatus(newStatus);
        Enrollment saved = enrollmentRepository.saveAndFlush(enrollment);
        return EnrollmentMapper.toResponse(saved);
    }

    /** Cancelling keeps the record as history. */
    @Transactional
    public EnrollmentResponse cancelEnrollment(Long id) {
        return updateStatus(id, EnrollmentStatus.CANCELLED);
    }

    /**
     * Applies a result from enrollment-status-events. The change and the processed-event record commit together,
     * so a redelivery is ignored. Only a PENDING enrollment changes: a late result never overrides a cancellation.
     */
    @Transactional
    public void applyProcessingResult(EnrollmentStatusEvent event) {
        if (processedEvents.existsById(event.eventId())) {
            log.info("Ignoring duplicate event {}", event.eventId());
            return;
        }
        Enrollment enrollment = findOrThrow(event.enrollmentId());
        if (enrollment.getStatus() == EnrollmentStatus.PENDING) {
            enrollment.changeStatus(EnrollmentStatus.valueOf(event.status()));
            log.info("Enrollment {} is now {}", enrollment.getEnrollmentId(), enrollment.getStatus());
        } else {
            log.info("Enrollment {} is already {}, ignoring {}", enrollment.getEnrollmentId(),
                    enrollment.getStatus(), event.status());
        }
        processedEvents.save(new ProcessedEvent(event.eventId()));
    }

    private void addToOutbox(Enrollment enrollment) {
        EnrollmentCreatedEvent event = new EnrollmentCreatedEvent(UUID.randomUUID().toString(),
                enrollment.getEnrollmentId(), enrollment.getStudentId(), enrollment.getCourseId(), Instant.now());
        outbox.save(new OutboxEvent(createdTopic, String.valueOf(event.studentId()),
                jsonMapper.writeValueAsString(event)));
    }

    private Enrollment findOrThrow(Long id) {
        return enrollmentRepository.findById(id).orElseThrow(() -> new EnrollmentNotFoundException(id));
    }
}
