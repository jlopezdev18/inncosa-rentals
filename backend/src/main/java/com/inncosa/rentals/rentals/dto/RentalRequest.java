package com.inncosa.rentals.rentals.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;

public record RentalRequest(@NotNull UUID clientId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid RentalItemRequest> items) { }
