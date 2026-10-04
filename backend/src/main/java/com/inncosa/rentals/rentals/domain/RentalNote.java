package com.inncosa.rentals.rentals.domain;
import com.inncosa.rentals.shared.notes.*;
import com.inncosa.rentals.audit.service.AuditSnapshot;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
@Entity @Table(name = "rental_notes")
public class RentalNote extends NoteFields {
    @Column(name = "rental_id", nullable = false) private UUID rentalId;
    @Column(name = "rental_item_id") private UUID rentalItemId;
    @Column(name = "original_rental_item_id") private UUID originalRentalItemId;
    @Column(name = "equipment_id") private UUID equipmentId;
    @Column(name = "equipment_code", length = 20) private String equipmentCode;
    @Column(name = "equipment_name", length = 120) private String equipmentName;
    protected RentalNote() { }
    public RentalNote(UUID rentalId, RentalItem item, UUID requestId, String description, LocalDate date, Instant now, String actor) {
        this.rentalId = rentalId;
        if (item != null) {
            rentalItemId = item.getId();
            originalRentalItemId = item.getId();
            equipmentId = item.getEquipment().getId();
            equipmentCode = item.getEquipment().getCode();
            equipmentName = item.getEquipment().getName();
        }
        initialize(requestId, fingerprint(description, date, originalRentalItemId), description, date, now, actor);
    }
    public static String fingerprint(String description, LocalDate date, UUID itemId) {
        return NoteFingerprint.of(description, date.toString(), itemId == null ? null : itemId.toString());
    }
    public void update(String description, LocalDate date, Instant now, String actor) { edit(description, date, now, actor); }
    @Override public AuditSnapshot snapshot() {
        return super.snapshot().safe("rentalId", rentalId.toString())
                .safe("rentalItemId", originalRentalItemId == null ? null : originalRentalItemId.toString())
                .safe("equipmentId", equipmentId == null ? null : equipmentId.toString());
    }
    public UUID getRentalId() { return rentalId; }
    public UUID getRentalItemId() { return rentalItemId; }
    public UUID getOriginalRentalItemId() { return originalRentalItemId; }
    public UUID getEquipmentId() { return equipmentId; }
    public String getEquipmentCode() { return equipmentCode; }
    public String getEquipmentName() { return equipmentName; }
}
