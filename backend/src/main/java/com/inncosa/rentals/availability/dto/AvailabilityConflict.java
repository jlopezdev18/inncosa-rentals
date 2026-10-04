package com.inncosa.rentals.availability.dto;

import java.time.LocalDate;
import java.util.UUID;

public record AvailabilityConflict(UUID equipmentId, String equipmentCode, String source,
        UUID referenceId, UUID rentalItemId, LocalDate startDate, LocalDate endDate) { }
