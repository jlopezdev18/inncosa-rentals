package com.inncosa.rentals.equipment.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record MaintenancePeriodRequest(
        @NotNull(message = "El inicio es obligatorio") LocalDate startDate,
        @NotNull(message = "El fin es obligatorio") LocalDate endDate,
        @NotBlank(message = "El motivo es obligatorio") @Size(max = 2000) String reason) {
    public MaintenancePeriodRequest {
        reason = reason == null ? null : reason.trim();
    }
}
