package com.inncosa.rentals.availability.dto;

import com.inncosa.rentals.availability.domain.DateInterval;
import com.inncosa.rentals.shared.error.BadRequestException;
import java.time.LocalDate;
import java.util.UUID;

public record AvailabilityWindow(UUID equipmentId, LocalDate startDate, LocalDate endDate,
        UUID excludedRentalItemId) {
    public AvailabilityWindow {
        if (equipmentId == null || endDate == null) {
            throw new BadRequestException("Máquina y fecha final son obligatorias");
        }
        new DateInterval(startDate, endDate);
    }

    public AvailabilityWindow(UUID equipmentId, LocalDate startDate, LocalDate endDate) {
        this(equipmentId, startDate, endDate, null);
    }
}
