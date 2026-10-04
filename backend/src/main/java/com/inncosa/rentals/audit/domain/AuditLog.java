package com.inncosa.rentals.audit.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id private UUID id;
    @Column(nullable = false, length = 120) private String actor;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private AuditAction action;
    @Enumerated(EnumType.STRING) @Column(name = "entity_type", nullable = false, length = 30) private AuditEntityType entityType;
    @Column(name = "entity_id", nullable = false) private UUID entityId;
    @Column(name = "equipment_id") private UUID equipmentId;
    @Column(name = "rental_id") private UUID rentalId;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    @Column(name = "changed_fields", nullable = false, columnDefinition = "text") private String changedFields;
    @Column(name = "previous_values", nullable = false, columnDefinition = "text") private String previousValues;
    @Column(name = "new_values", nullable = false, columnDefinition = "text") private String newValues;

    protected AuditLog() { }
    public AuditLog(String actor, AuditAction action, AuditEntityType entityType, UUID entityId,
            UUID equipmentId, UUID rentalId, Instant occurredAt, String changedFields, String previousValues, String newValues) {
        this.id = UUID.randomUUID();
        this.actor = actor;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.equipmentId = equipmentId;
        this.rentalId = rentalId;
        this.occurredAt = occurredAt;
        this.changedFields = changedFields;
        this.previousValues = previousValues;
        this.newValues = newValues;
    }
    public UUID getId() { return id; }
    public String getActor() { return actor; }
    public AuditAction getAction() { return action; }
    public AuditEntityType getEntityType() { return entityType; }
    public UUID getEntityId() { return entityId; }
    public UUID getEquipmentId() { return equipmentId; }
    public UUID getRentalId() { return rentalId; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getChangedFields() { return changedFields; }
    public String getPreviousValues() { return previousValues; }
    public String getNewValues() { return newValues; }
}
