package com.inncosa.rentals.rentals.dto;

import jakarta.validation.constraints.*;

public record RentalCancelRequest(@NotBlank @Size(max = 2000) String reason) {
    public RentalCancelRequest { reason = reason == null ? null : reason.strip(); }
}
