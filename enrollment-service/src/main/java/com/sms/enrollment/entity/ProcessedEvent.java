package com.sms.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.domain.Persistable;

/** Ids of events already handled, so a redelivered message has no second effect. */
@Entity
@Table(name = "processed_events")
public class ProcessedEvent implements Persistable<String> {

    @Id
    @Column(name = "event_id", length = 100)
    private String eventId;

    protected ProcessedEvent() {
        // required by JPA
    }

    public ProcessedEvent(String eventId) {
        this.eventId = eventId;
    }

    @Override
    public String getId() {
        return eventId;
    }

    /** Always insert, never update: a duplicate must hit the primary key and roll the transaction back. */
    @Override
    public boolean isNew() {
        return true;
    }
}
