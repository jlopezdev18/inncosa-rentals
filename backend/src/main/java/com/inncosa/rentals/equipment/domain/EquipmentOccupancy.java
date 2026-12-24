package com.inncosa.rentals.equipment.domain;

import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A rental item or maintenance period that occupies a machine.
 * {@code itemStatus}, {@code rentalId} and {@code clientName} are null for maintenance.
 */
public record EquipmentOccupancy(Source source, RentalStatus itemStatus, LocalDate startDate,
        LocalDate endDate, UUID rentalId, String clientName) {

    public enum Source { RENTAL, MAINTENANCE }

    public static EquipmentOccupancy rental(RentalStatus status, LocalDate start, LocalDate end,
            UUID rentalId, String clientName) {
        return new EquipmentOccupancy(Source.RENTAL, status, start, end, rentalId, clientName);
    }

    public static EquipmentOccupancy maintenance(LocalDate start, LocalDate end) {
        return new EquipmentOccupancy(Source.MAINTENANCE, null, start, end, null, null);
    }
}
