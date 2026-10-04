package com.inncosa.rentals.rentals.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RentalExtensionRequest(@NotNull UUID requestId, @NotNull LocalDate newReturnDate,
        @NotNull @DecimalMin("0") @Digits(integer = 21, fraction = 2) BigDecimal additionalPrice,
        @NotBlank @Size(max = 2000) String reason) {
    public RentalExtensionRequest { reason = reason == null ? null : reason.strip(); }
}
