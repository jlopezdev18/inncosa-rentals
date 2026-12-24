package com.inncosa.rentals.equipment.domain;

import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Derives the status shown for a machine. AVAILABLE, MAINTENANCE and INACTIVE are stored
 * manually; RESERVED and RENTED are never stored and always come from confirmed rentals.
 */
public final class EquipmentDisplayStatus {
    public static final int MAX_PERIODS = 3;
    private static final Set<RentalStatus> OCCUPYING =
            Set.of(RentalStatus.RESERVED, RentalStatus.ACTIVE, RentalStatus.OVERDUE);

    public record Result(EquipmentStatus status, List<EquipmentPeriod> periods) { }

    private EquipmentDisplayStatus() { }

    public static Result resolve(EquipmentStatus stored, List<EquipmentOccupancy> occupancies, LocalDate today) {
        List<EquipmentPeriod> periods = occupancies.stream()
                .map(occupancy -> period(occupancy, today))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(EquipmentPeriod::startDate)
                        .thenComparing(EquipmentPeriod::endDate))
                .toList();

        EquipmentStatus status;
        if (stored == EquipmentStatus.INACTIVE || stored == EquipmentStatus.MAINTENANCE) {
            status = stored;
        } else if (periods.stream().anyMatch(p -> p.kind() == EquipmentStatus.MAINTENANCE && covers(p, today))) {
            status = EquipmentStatus.MAINTENANCE;
        } else if (periods.stream().anyMatch(p -> p.kind() == EquipmentStatus.RENTED)) {
            status = EquipmentStatus.RENTED;
        } else if (periods.stream().anyMatch(p -> p.kind() == EquipmentStatus.RESERVED)) {
            status = EquipmentStatus.RESERVED;
        } else {
            status = EquipmentStatus.AVAILABLE;
        }
        return new Result(status, periods.stream().limit(MAX_PERIODS).toList());
    }

    /** Returns null for occupancies that no longer matter today. */
    private static EquipmentPeriod period(EquipmentOccupancy occupancy, LocalDate today) {
        if (occupancy.source() == EquipmentOccupancy.Source.MAINTENANCE) {
            return occupancy.endDate().isBefore(today) ? null
                    : new EquipmentPeriod(EquipmentStatus.MAINTENANCE, occupancy.startDate(), occupancy.endDate(), null, null);
        }
        if (!OCCUPYING.contains(occupancy.itemStatus())) return null;
        EquipmentStatus kind;
        if (occupancy.startDate().isAfter(today)) {
            kind = EquipmentStatus.RESERVED;
        } else if (!occupancy.endDate().isBefore(today) || occupancy.itemStatus() != RentalStatus.RESERVED) {
            // Started and not past its end; ACTIVE/OVERDUE items stay rented until a return is recorded.
            kind = EquipmentStatus.RENTED;
        } else {
            return null;
        }
        return new EquipmentPeriod(kind, occupancy.startDate(), occupancy.endDate(),
                occupancy.rentalId(), occupancy.clientName());
    }

    private static boolean covers(EquipmentPeriod period, LocalDate day) {
        return !period.startDate().isAfter(day) && !period.endDate().isBefore(day);
    }
}
