package com.inncosa.rentals.rentals.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Derives the agreed quantity from the chosen dates. The machine goes out on the start date and
 * comes back on the return date, so the 17th to the 20th is 3 days. Partial weeks or months count
 * as a full unit, and every rental counts at least one unit. FIXED rentals always count 1.
 */
public final class RentalPeriod {
    private RentalPeriod() { }

    public static int quantity(PricingType type, LocalDate start, LocalDate end) {
        long days = ChronoUnit.DAYS.between(start, end);
        long units = switch (type) {
            case DAILY -> days;
            case WEEKLY -> (days + 6) / 7;
            case MONTHLY -> {
                long months = ChronoUnit.MONTHS.between(start, end);
                yield start.plusMonths(months).isBefore(end) ? months + 1 : months;
            }
            case FIXED -> 1;
        };
        return (int) Math.min(Math.max(units, 1), 1_000_000);
    }
}
