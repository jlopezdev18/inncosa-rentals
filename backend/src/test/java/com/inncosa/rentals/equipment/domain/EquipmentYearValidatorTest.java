package com.inncosa.rentals.equipment.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inncosa.rentals.shared.error.BadRequestException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class EquipmentYearValidatorTest {

    private final EquipmentYearValidator validator = new EquipmentYearValidator(
            Clock.fixed(Instant.parse("2026-09-15T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void validateAllowsNullAndYearsInsideRange() {
        assertThatCode(() -> validator.validate(null)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(1900)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(2027)).doesNotThrowAnyException();
    }

    @Test
    void validateRejectsYearsOutsideRange() {
        assertThatThrownBy(() -> validator.validate(1899))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("between 1900 and 2027");

        assertThatThrownBy(() -> validator.validate(2028))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("between 1900 and 2027");
    }
}
