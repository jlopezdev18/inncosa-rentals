package com.inncosa.rentals.availability.domain;

import static org.assertj.core.api.Assertions.*;
import com.inncosa.rentals.shared.error.BadRequestException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DateIntervalTest {
    @ParameterizedTest
    @CsvSource({"03,05,true", "02,03,true", "05,06,true", "04,04,true", "01,07,true", "01,02,false", "06,07,false"})
    void datesAreInclusiveAndOverlapIsSymmetric(String start, String end, boolean expected) {
        var booked = new DateInterval(date("03"), date("05"));
        var proposed = new DateInterval(date(start), date(end));
        assertThat(booked.overlaps(proposed)).isEqualTo(expected);
        assertThat(proposed.overlaps(booked)).isEqualTo(expected);
    }

    @Test
    void singleDayOccupancyConflictsOnThatDayOnly() {
        var single = new DateInterval(date("03"), date("03"));
        assertThat(single.overlaps(single)).isTrue();
        assertThat(single.overlaps(new DateInterval(date("04"), date("04")))).isFalse();
    }

    @Test
    void openOccupancyBlocksAllSubsequentDatesButNotEarlierDates() {
        var open = new DateInterval(date("03"), null);
        assertThat(open.overlaps(new DateInterval(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 2, 1)))).isTrue();
        assertThat(open.overlaps(new DateInterval(date("01"), date("02")))).isFalse();
        assertThat(open.overlaps(new DateInterval(date("04"), null))).isTrue();
    }

    @Test
    void invertedAndMissingStartAreRejected() {
        assertThatThrownBy(() -> new DateInterval(date("05"), date("03"))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> new DateInterval(null, date("03"))).isInstanceOf(BadRequestException.class);
    }

    private LocalDate date(String day) { return LocalDate.parse("2026-10-" + day); }
}
