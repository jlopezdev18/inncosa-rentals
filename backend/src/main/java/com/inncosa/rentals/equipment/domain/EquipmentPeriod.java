package com.inncosa.rentals.equipment.domain;

import java.time.LocalDate;
import java.util.UUID;

/** A dated period shown next to a machine: kind is RESERVED, RENTED or MAINTENANCE. */
public record EquipmentPeriod(EquipmentStatus kind, LocalDate startDate, LocalDate endDate,
        UUID rentalId, String clientName) {
}
