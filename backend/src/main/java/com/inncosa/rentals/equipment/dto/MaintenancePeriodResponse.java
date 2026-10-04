package com.inncosa.rentals.equipment.dto;

import com.inncosa.rentals.equipment.domain.MaintenancePeriod;
import java.time.*;
import java.util.UUID;

public record MaintenancePeriodResponse(UUID id, UUID equipmentId, LocalDate startDate, LocalDate endDate,
        String reason, Instant createdAt, String createdBy, Instant updatedAt, String updatedBy, Instant cancelledAt) {
    public static MaintenancePeriodResponse from(MaintenancePeriod period) {
        return new MaintenancePeriodResponse(period.getId(), period.getEquipment().getId(), period.getStartDate(),
                period.getEndDate(), period.getReason(), period.getCreatedAt(), period.getCreatedBy(),
                period.getUpdatedAt(), period.getUpdatedBy(), period.getCancelledAt());
    }
}
