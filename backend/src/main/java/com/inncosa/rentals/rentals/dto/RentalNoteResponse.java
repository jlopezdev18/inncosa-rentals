package com.inncosa.rentals.rentals.dto;
import com.inncosa.rentals.rentals.domain.*;
import java.time.*;
import java.util.UUID;
public record RentalNoteResponse(UUID id, UUID rentalId, UUID requestId,
        String description, LocalDate eventDate, UUID rentalItemId, UUID originalRentalItemId, UUID equipmentId, String equipmentCode, String equipmentName, Long version,
        Instant createdAt, String createdBy, Instant updatedAt, String updatedBy) {
    public static RentalNoteResponse from(RentalNote note) {
        return new RentalNoteResponse(note.getId(), note.getRentalId(), note.getRequestId(),
                note.getDescription(), note.getEventDate(), note.getRentalItemId(), note.getOriginalRentalItemId(), note.getEquipmentId(), note.getEquipmentCode(), note.getEquipmentName(),
                note.getVersion(), note.getCreatedAt(), note.getCreatedBy(), note.getUpdatedAt(), note.getUpdatedBy());
    }
}
