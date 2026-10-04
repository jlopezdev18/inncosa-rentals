package com.inncosa.rentals.shared.notes;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import com.inncosa.rentals.audit.service.AuditSnapshot;

@MappedSuperclass
public abstract class NoteFields {
    @Id protected UUID id;
    @Column(name = "request_id", nullable = false) private UUID requestId;
    @Column(name = "creation_fingerprint", nullable = false, length = 64) private String creationFingerprint;
    @Column(nullable = false, length = 2000) protected String description;
    @Column(name = "event_date", nullable = false) protected LocalDate eventDate;
    @Version @Column(nullable = false) private Long version;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120) private String createdBy;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "updated_by", nullable = false, length = 120) private String updatedBy;

    protected void initialize(UUID requestId, String fingerprint, String description, LocalDate eventDate, Instant now, String actor) {
        id = UUID.randomUUID();
        this.requestId = requestId;
        creationFingerprint = fingerprint;
        createdAt = now;
        createdBy = actor;
        edit(description, eventDate, now, actor);
    }
    protected void edit(String description, LocalDate eventDate, Instant now, String actor) {
        this.description = description;
        this.eventDate = eventDate;
        updatedAt = now;
        updatedBy = actor;
    }
    public boolean matchesCreation(String fingerprint) { return creationFingerprint.equals(fingerprint); }
    public AuditSnapshot snapshot() { return new AuditSnapshot().text("description", description).safe("eventDate", eventDate.toString()); }
    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public String getDescription() { return description; }
    public LocalDate getEventDate() { return eventDate; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}
