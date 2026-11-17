package com.inncosa.rentals.rentals.domain;

import java.time.LocalDate;

/**
 * Ties the expected return date to the agreed quantity: the machine goes out on the start
 * date and comes back after the agreed days, weeks or months (3 days from the 17th returns
 * on the 20th). FIXED rentals keep free dates.
 */
public final class RentalPeriod {
    private RentalPeriod() { }

    /** Returns null when the pricing type does not determine the return date. */
    public static LocalDate expectedReturn(PricingType type, LocalDate start, int quantity) {
        return switch (type) {
            case DAILY -> start.plusDays(quantity);
            case WEEKLY -> start.plusWeeks(quantity);
            case MONTHLY -> start.plusMonths(quantity);
            case FIXED -> null;
        };
    }
}
