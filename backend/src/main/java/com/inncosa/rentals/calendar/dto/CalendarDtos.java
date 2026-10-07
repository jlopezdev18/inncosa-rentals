package com.inncosa.rentals.calendar.dto;

import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CalendarDtos {
    private CalendarDtos() { }
    public enum EventType { RENTAL, DELIVERY, EXPECTED_RETURN, RETURN, EXTENSION, MAINTENANCE }
    public record Event(String id, EventType type, String title, LocalDate startDate, LocalDate endDate,
            UUID equipmentId, String equipmentCode, String equipmentName, UUID rentalId, UUID rentalItemId,
            UUID clientId, String clientName, UUID extensionId, UUID maintenanceId, RentalStatus status,
            long overdueDays, boolean openEnded, LocalDate expectedReturnDate, LocalDate actualReturnDate,
            LocalDate previousReturnDate, LocalDate newReturnDate, String reason) { }
    public record Response(LocalDate from, LocalDate to, LocalDate today, String timeZone, List<Event> events) { }
}
