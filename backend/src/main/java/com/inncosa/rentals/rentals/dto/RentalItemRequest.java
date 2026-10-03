package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.rentals.domain.PricingType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

// Validate the original numeric quantity before conversion: JSON float-to-int coercion truncates fractions.
public record RentalItemRequest(
        @NotNull UUID equipmentId,
        @NotNull PricingType pricingType,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 12, fraction = 2) BigDecimal unitPrice,
        @NotNull @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 0) BigDecimal quantity,
        @NotNull LocalDate startDate,
        @NotNull LocalDate expectedReturnDate) { }
