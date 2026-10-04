package com.inncosa.rentals.rentals.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record RentalNoteUpdateRequest(@NotBlank @Size(max = 2000) String description,
        @NotNull LocalDate eventDate, @NotNull @PositiveOrZero Long version) {
    public RentalNoteUpdateRequest { if (description != null) description = description.trim(); }
}
