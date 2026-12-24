package com.inncosa.rentals.rentals.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RentalPeriodTest {
    @ParameterizedTest
    @CsvSource({
            "DAILY,2026-11-17,2026-11-17,1",
            "DAILY,2026-11-17,2026-11-18,1",
            "DAILY,2026-11-17,2026-11-20,3",
            "WEEKLY,2026-11-17,2026-11-24,1",
            "WEEKLY,2026-11-17,2026-11-27,2",
            "WEEKLY,2026-11-17,2026-12-01,2",
            "MONTHLY,2026-11-17,2027-01-17,2",
            "MONTHLY,2026-11-17,2027-01-18,3",
            "MONTHLY,2027-01-31,2027-02-28,1",
            "FIXED,2026-11-17,2026-12-30,1",
    })
    void quantityComesFromTheDatesAndPartialUnitsCountAsFull(PricingType type, LocalDate start, LocalDate end, int expected) {
        assertThat(RentalPeriod.quantity(type, start, end)).isEqualTo(expected);
    }
}
