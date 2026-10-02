package com.inncosa.rentals.equipment.domain;

import com.inncosa.rentals.shared.error.BadRequestException;
import java.time.Clock;
import java.time.Year;
import org.springframework.stereotype.Component;

@Component
public class EquipmentYearValidator {

    private static final int MINIMUM_YEAR = 1900;

    private final Clock clock;

    public EquipmentYearValidator(Clock clock) {
        this.clock = clock;
    }

    public void validate(Integer year) {
        if (year == null) {
            return;
        }

        int maximumYear = Year.now(clock).getValue() + 1;
        if (year < MINIMUM_YEAR || year > maximumYear) {
            throw new BadRequestException("Equipment year must be between %d and %d".formatted(MINIMUM_YEAR, maximumYear));
        }
    }
}
