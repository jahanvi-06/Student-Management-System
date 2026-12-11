package com.sms.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.ZoneOffset;

/** studentId and courseId are plain ids: those records live in other services' databases. */
@Entity
@Table(name = "enrollments",
        uniqueConstraints = @UniqueConstraint(name = "uk_enrollments_active", columnNames = "active_key"))
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "enrollment_id")
    private Long enrollmentId;

    @Column(name = "student_id", nullable = false, updatable = false)
    private Long studentId;

    @Column(name = "course_id", nullable = false, updatable = false)
    private Long courseId;

    @Column(name = "enrollment_date", nullable = false, updatable = false)
    private LocalDate enrollmentDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private EnrollmentStatus status;

    /**
     * "studentId:courseId" while the enrollment is active, otherwise null. The unique constraint on it stops two
     * simultaneous requests from creating two active enrollments (MySQL allows any number of nulls).
     */
    @Column(name = "active_key", length = 41)
    private String activeKey;

    /** Stops two simultaneous status changes (e.g. confirm and cancel) from overwriting each other. */
    @Version
    private Long version;

    protected Enrollment() {
        // required by JPA
    }

    public Enrollment(Long studentId, Long courseId) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.enrollmentDate = LocalDate.now(ZoneOffset.UTC);
        changeStatus(EnrollmentStatus.PENDING);
    }

    public void changeStatus(EnrollmentStatus newStatus) {
        this.status = newStatus;
        this.activeKey = newStatus.isActive() ? studentId + ":" + courseId : null;
    }

    public Long getEnrollmentId() { return enrollmentId; }
    public Long getStudentId() { return studentId; }
    public Long getCourseId() { return courseId; }
    public LocalDate getEnrollmentDate() { return enrollmentDate; }
    public EnrollmentStatus getStatus() { return status; }
}
