package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.rentals.domain.PricingType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Send either {@code agreedPrice} (the total value of the rental) or {@code unitPrice}
 * (multiplied by the quantity). The quantity is derived from the dates; when sent, it must match.
 */
// Validate the original numeric quantity before conversion: JSON float-to-int coercion truncates fractions.
public record RentalItemRequest(
        @NotNull UUID equipmentId,
        @NotNull PricingType pricingType,
        @DecimalMin(value = "0", inclusive = false) @Digits(integer = 12, fraction = 2) BigDecimal unitPrice,
        @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 0) BigDecimal quantity,
        @NotNull LocalDate startDate,
        @NotNull LocalDate expectedReturnDate,
        @DecimalMin(value = "0", inclusive = false) @Digits(integer = 12, fraction = 2) BigDecimal agreedPrice) { }
