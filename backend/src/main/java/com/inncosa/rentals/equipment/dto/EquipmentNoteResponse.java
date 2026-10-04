package com.inncosa.rentals.equipment.dto;
import com.inncosa.rentals.equipment.domain.*;
import java.time.*;
import java.util.UUID;
public record EquipmentNoteResponse(UUID id, UUID equipmentId, UUID requestId,
        String description, LocalDate eventDate, EquipmentNoteType noteType, Long version,
        Instant createdAt, String createdBy, Instant updatedAt, String updatedBy) {
    public static EquipmentNoteResponse from(EquipmentNote note) {
        return new EquipmentNoteResponse(note.getId(), note.getEquipmentId(), note.getRequestId(),
                note.getDescription(), note.getEventDate(), note.getNoteType(),
                note.getVersion(), note.getCreatedAt(), note.getCreatedBy(), note.getUpdatedAt(), note.getUpdatedBy());
    }
}
