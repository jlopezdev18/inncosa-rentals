package com.inncosa.rentals.equipment.dto;
import com.inncosa.rentals.equipment.domain.EquipmentNoteType;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;
public record EquipmentNoteCreateRequest(@NotNull UUID requestId,
        @NotBlank @Size(max = 2000) String description, @NotNull LocalDate eventDate, @NotNull EquipmentNoteType noteType) {
    public EquipmentNoteCreateRequest { if (description != null) description = description.trim(); }
}
