package com.inncosa.rentals.equipment.dto;

import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import jakarta.validation.constraints.NotNull;

public record EquipmentStatusUpdateRequest(@NotNull EquipmentStatus status) {
}
