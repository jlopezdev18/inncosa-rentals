package com.inncosa.rentals.equipment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipmentUpdateRequest(
        @NotBlank @Size(max = 120, message = "must not exceed 120 characters") String name,
        @NotBlank String description,
        @Size(max = 120, message = "must not exceed 120 characters") String brand,
        @Size(max = 120, message = "must not exceed 120 characters") String model,
        Integer year,
        @Size(max = 500, message = "must not exceed 500 characters") String mainPhotoKey) {
}
