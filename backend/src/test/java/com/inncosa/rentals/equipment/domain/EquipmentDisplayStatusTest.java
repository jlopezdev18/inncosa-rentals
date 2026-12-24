package com.inncosa.rentals.equipment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EquipmentDisplayStatusTest {
    private static final LocalDate TODAY = LocalDate.parse("2026-11-17");

    private static EquipmentOccupancy rental(RentalStatus status, String start, String end) {
        return EquipmentOccupancy.rental(status, LocalDate.parse(start), LocalDate.parse(end), UUID.randomUUID(), "Cliente");
    }

    private static EquipmentDisplayStatus.Result resolve(EquipmentStatus stored, EquipmentOccupancy... occupancies) {
        return EquipmentDisplayStatus.resolve(stored, List.of(occupancies), TODAY);
    }

    @Test
    void confirmedRentalBeforeStartIsReserved() {
        var result = resolve(EquipmentStatus.AVAILABLE, rental(RentalStatus.RESERVED, "2026-11-18", "2026-11-20"));
        assertThat(result.status()).isEqualTo(EquipmentStatus.RESERVED);
        assertThat(result.periods()).singleElement().satisfies(p -> {
            assertThat(p.kind()).isEqualTo(EquipmentStatus.RESERVED);
            assertThat(p.startDate()).isEqualTo(LocalDate.parse("2026-11-18"));
            assertThat(p.endDate()).isEqualTo(LocalDate.parse("2026-11-20"));
        });
    }

    @Test
    void rentalIsRentedFromItsStartDayThroughItsEndDay() {
        assertThat(resolve(EquipmentStatus.AVAILABLE, rental(RentalStatus.RESERVED, "2026-11-17", "2026-11-19")).status())
                .isEqualTo(EquipmentStatus.RENTED);
        assertThat(resolve(EquipmentStatus.AVAILABLE, rental(RentalStatus.RESERVED, "2026-11-10", "2026-11-17")).status())
                .isEqualTo(EquipmentStatus.RENTED);
    }

    @Test
    void reservationPastItsEndNoLongerOccupies() {
        var result = resolve(EquipmentStatus.AVAILABLE, rental(RentalStatus.RESERVED, "2026-11-10", "2026-11-16"));
        assertThat(result.status()).isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(result.periods()).isEmpty();
    }

    @Test
    void activeOrOverdueItemStaysRentedUntilReturned() {
        assertThat(resolve(EquipmentStatus.AVAILABLE, rental(RentalStatus.OVERDUE, "2026-11-01", "2026-11-05")).status())
                .isEqualTo(EquipmentStatus.RENTED);
        assertThat(resolve(EquipmentStatus.AVAILABLE, rental(RentalStatus.ACTIVE, "2026-11-01", "2026-11-05")).status())
                .isEqualTo(EquipmentStatus.RENTED);
    }

    @Test
    void rentedTodayWinsOverUpcomingReservationAndBothPeriodsAreListedInOrder() {
        var result = resolve(EquipmentStatus.AVAILABLE,
                rental(RentalStatus.RESERVED, "2026-11-25", "2026-11-26"),
                rental(RentalStatus.RESERVED, "2026-11-15", "2026-11-18"));
        assertThat(result.status()).isEqualTo(EquipmentStatus.RENTED);
        assertThat(result.periods()).extracting(EquipmentPeriod::kind)
                .containsExactly(EquipmentStatus.RENTED, EquipmentStatus.RESERVED);
    }

    @Test
    void scheduledMaintenanceCoveringTodayShowsMaintenance() {
        var result = resolve(EquipmentStatus.AVAILABLE,
                EquipmentOccupancy.maintenance(LocalDate.parse("2026-11-16"), LocalDate.parse("2026-11-18")),
                rental(RentalStatus.RESERVED, "2026-11-20", "2026-11-21"));
        assertThat(result.status()).isEqualTo(EquipmentStatus.MAINTENANCE);
    }

    @Test
    void futureMaintenanceIsListedButDoesNotChangeStatus() {
        var result = resolve(EquipmentStatus.AVAILABLE,
                EquipmentOccupancy.maintenance(LocalDate.parse("2026-11-20"), LocalDate.parse("2026-11-21")));
        assertThat(result.status()).isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(result.periods()).extracting(EquipmentPeriod::kind).containsExactly(EquipmentStatus.MAINTENANCE);
    }

    @Test
    void manualInactiveAndMaintenanceTakePriority() {
        var rented = rental(RentalStatus.RESERVED, "2026-11-17", "2026-11-19");
        assertThat(resolve(EquipmentStatus.INACTIVE, rented).status()).isEqualTo(EquipmentStatus.INACTIVE);
        assertThat(resolve(EquipmentStatus.MAINTENANCE, rented).status()).isEqualTo(EquipmentStatus.MAINTENANCE);
    }

    @Test
    void draftCancelledAndReturnedItemsAreIgnored() {
        var result = resolve(EquipmentStatus.AVAILABLE,
                rental(RentalStatus.DRAFT, "2026-11-17", "2026-11-19"),
                rental(RentalStatus.CANCELLED, "2026-11-17", "2026-11-19"),
                rental(RentalStatus.RETURNED, "2026-11-17", "2026-11-19"));
        assertThat(result.status()).isEqualTo(EquipmentStatus.AVAILABLE);
        assertThat(result.periods()).isEmpty();
    }

    @Test
    void listsAtMostThreePeriods() {
        var result = resolve(EquipmentStatus.AVAILABLE,
                rental(RentalStatus.RESERVED, "2026-11-20", "2026-11-20"),
                rental(RentalStatus.RESERVED, "2026-11-21", "2026-11-21"),
                rental(RentalStatus.RESERVED, "2026-11-22", "2026-11-22"),
                rental(RentalStatus.RESERVED, "2026-11-23", "2026-11-23"));
        assertThat(result.periods()).hasSize(EquipmentDisplayStatus.MAX_PERIODS);
    }
}
