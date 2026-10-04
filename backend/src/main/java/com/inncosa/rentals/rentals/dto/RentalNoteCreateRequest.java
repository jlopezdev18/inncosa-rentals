package com.inncosa.rentals.rentals.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;
public record RentalNoteCreateRequest(@NotNull UUID requestId,
        @NotBlank @Size(max = 2000) String description, @NotNull LocalDate eventDate, UUID rentalItemId) {
    public RentalNoteCreateRequest { if (description != null) description = description.trim(); }
}
