package com.inncosa.rentals.rentals.domain;

import java.time.LocalDate;
import java.util.UUID;

/** Published when a machine of a rental gets a later return date. Listeners see it after the commit. */
public record RentalExtendedEvent(UUID rentalId, UUID extensionId, String clientName, String equipmentCode,
        String equipmentName, LocalDate newReturnDate, String actorName) { }
