package com.inncosa.rentals.equipment.dto;

import com.inncosa.rentals.equipment.domain.Equipment;
import org.springframework.stereotype.Component;

@Component
public class EquipmentMapper {

    public EquipmentResponse toResponse(Equipment equipment) {
        return new EquipmentResponse(
                equipment.getId(),
                equipment.getCode(),
                equipment.getName(),
                equipment.getDescription(),
                equipment.getBrand(),
                equipment.getModel(),
                equipment.getYear(),
                equipment.getStatus(),
                equipment.getMainPhotoKey(),
                equipment.getCreatedAt(),
                equipment.getCreatedBy(),
                equipment.getUpdatedAt(),
                equipment.getUpdatedBy());
    }
}
