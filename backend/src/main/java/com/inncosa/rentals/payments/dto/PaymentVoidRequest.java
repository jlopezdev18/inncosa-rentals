package com.inncosa.rentals.payments.dto;

import jakarta.validation.constraints.*;

public record PaymentVoidRequest(@NotBlank @Size(max = 2000) String reason) {
    public PaymentVoidRequest { reason = reason == null ? null : reason.strip(); }
}
