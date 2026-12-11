package com.sms.enrollment.entity;

/** PENDING can become CONFIRMED, REJECTED or CANCELLED; CONFIRMED can only be CANCELLED; the rest are final. */
public enum EnrollmentStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED;

    public boolean canChangeTo(EnrollmentStatus next) {
        return switch (this) {
            case PENDING -> next != PENDING;
            case CONFIRMED -> next == CANCELLED;
            case REJECTED, CANCELLED -> false;
        };
    }

    /** An active enrollment blocks another one for the same student and course. */
    public boolean isActive() {
        return this == PENDING || this == CONFIRMED;
    }
}
