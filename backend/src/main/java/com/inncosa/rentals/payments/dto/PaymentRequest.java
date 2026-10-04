package com.inncosa.rentals.payments.dto;

import com.inncosa.rentals.payments.domain.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PaymentRequest(@NotNull UUID requestId,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 21, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod paymentMethod, @Size(max = 200) String reference,
        @NotNull LocalDate paymentDate, @Size(max = 2000) String notes) {
    public PaymentRequest {
        reference = clean(reference);
        notes = clean(notes);
    }
    private static String clean(String value) { return value == null || value.isBlank() ? null : value.strip(); }
}
