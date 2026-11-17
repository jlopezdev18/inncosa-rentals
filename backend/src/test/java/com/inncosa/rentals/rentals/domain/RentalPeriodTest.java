package com.inncosa.rentals.rentals.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RentalPeriodTest {
    @ParameterizedTest
    @CsvSource({
            "DAILY,2026-11-17,1,2026-11-18",
            "DAILY,2026-11-17,3,2026-11-20",
            "WEEKLY,2026-11-17,2,2026-12-01",
            "MONTHLY,2026-11-17,2,2027-01-17",
            "MONTHLY,2027-01-31,1,2027-02-28",
    })
    void returnDateIsStartPlusAgreedQuantity(PricingType type, LocalDate start, int quantity, LocalDate expected) {
        assertThat(RentalPeriod.expectedReturn(type, start, quantity)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"2026-11-17,1"})
    void fixedRentalsKeepFreeDates(LocalDate start, int quantity) {
        assertThat(RentalPeriod.expectedReturn(PricingType.FIXED, start, quantity)).isNull();
    }
}
