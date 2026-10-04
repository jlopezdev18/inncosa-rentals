package com.inncosa.rentals.availability.domain;

import com.inncosa.rentals.shared.error.BadRequestException;
import java.time.LocalDate;

/** Inclusive dates; a null end represents an occupancy awaiting return. */
public record DateInterval(LocalDate start, LocalDate end) {
    public DateInterval {
        if (start == null || (end != null && end.isBefore(start))) {
            throw new BadRequestException("El fin debe ser igual o posterior al inicio");
        }
    }

    public boolean overlaps(DateInterval other) {
        return (other.end == null || !start.isAfter(other.end))
                && (end == null || !other.start.isAfter(end));
    }
}
