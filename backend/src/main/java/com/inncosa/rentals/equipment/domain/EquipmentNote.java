package com.inncosa.rentals.equipment.domain;
import com.inncosa.rentals.shared.notes.*;
import com.inncosa.rentals.audit.service.AuditSnapshot;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity @Table(name = "equipment_notes")
public class EquipmentNote extends NoteFields {
    @Column(name = "equipment_id", nullable = false) private UUID equipmentId;
    @Enumerated(EnumType.STRING) @Column(name = "note_type", nullable = false, length = 30) private EquipmentNoteType noteType;
    protected EquipmentNote() { }
    public EquipmentNote(UUID equipmentId, UUID requestId, String description, LocalDate date, EquipmentNoteType type, Instant now, String actor) {
        this.equipmentId = equipmentId;
        noteType = type;
        initialize(requestId, fingerprint(description, date, type), description, date, now, actor);
    }
    public static String fingerprint(String description, LocalDate date, EquipmentNoteType type) {
        return NoteFingerprint.of(description, date.toString(), type.name());
    }
    public void update(String description, LocalDate date, EquipmentNoteType type, Instant now, String actor) {
        noteType = type;
        edit(description, date, now, actor);
    }
    @Override public AuditSnapshot snapshot() { return super.snapshot().safe("noteType", noteType.name()).safe("equipmentId", equipmentId.toString()); }
    public UUID getEquipmentId() { return equipmentId; }
    public EquipmentNoteType getNoteType() { return noteType; }
}
