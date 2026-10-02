package com.inncosa.rentals.equipment.dto;

import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import java.time.Instant;
import java.util.UUID;

public record EquipmentResponse(
        UUID id,
        String code,
        String name,
        String description,
        String brand,
        String model,
        Integer year,
        EquipmentStatus status,
        String mainPhotoKey,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy) {
}
