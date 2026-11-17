package com.inncosa.rentals.equipment.dto;

import com.inncosa.rentals.equipment.domain.EquipmentPeriod;
import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * {@code status} is the manually stored state (AVAILABLE, MAINTENANCE or INACTIVE);
 * {@code displayStatus} also reflects confirmed rentals and scheduled maintenance.
 */
public record EquipmentResponse(
        UUID id,
        String code,
        String name,
        String description,
        String brand,
        String model,
        Integer year,
        EquipmentStatus status,
        EquipmentStatus displayStatus,
        List<EquipmentPeriod> periods,
        String mainPhotoKey,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy) {
}
