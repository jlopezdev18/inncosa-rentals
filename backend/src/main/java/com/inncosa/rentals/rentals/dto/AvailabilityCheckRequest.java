package com.inncosa.rentals.rentals.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** The machines and dates of a rental that is about to be reserved. */
public record AvailabilityCheckRequest(@NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items) {
    public record Item(@NotNull UUID equipmentId, @NotNull LocalDate startDate, @NotNull LocalDate expectedReturnDate) { }
}
