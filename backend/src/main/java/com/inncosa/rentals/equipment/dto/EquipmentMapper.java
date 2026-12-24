package com.inncosa.rentals.equipment.dto;

import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.equipment.domain.EquipmentDisplayStatus;
import com.inncosa.rentals.equipment.repository.EquipmentOccupancyRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EquipmentMapper {
    private final EquipmentOccupancyRepository occupancies;
    private final Clock clock;
    private final ZoneId zone;

    public EquipmentMapper(EquipmentOccupancyRepository occupancies, Clock clock,
            @Value("${app.time-zone:America/Tegucigalpa}") String zone) {
        this.occupancies = occupancies;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    public EquipmentResponse toResponse(Equipment equipment) {
        return toResponses(List.of(equipment)).getFirst();
    }

    /** Loads rentals and maintenance for all machines at once to avoid one query per machine. */
    public List<EquipmentResponse> toResponses(List<Equipment> equipment) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        var byMachine = occupancies.findCurrentAndUpcoming(equipment.stream().map(Equipment::getId).toList(), today);
        return equipment.stream()
                .map(machine -> toResponse(machine, EquipmentDisplayStatus.resolve(
                        machine.getStatus(), byMachine.getOrDefault(machine.getId(), List.of()), today)))
                .toList();
    }

    private EquipmentResponse toResponse(Equipment equipment, EquipmentDisplayStatus.Result display) {
        return new EquipmentResponse(
                equipment.getId(),
                equipment.getCode(),
                equipment.getName(),
                equipment.getDescription(),
                equipment.getBrand(),
                equipment.getModel(),
                equipment.getYear(),
                equipment.getStatus(),
                display.status(),
                display.periods(),
                equipment.getMainPhotoKey(),
                equipment.getCreatedAt(),
                equipment.getCreatedBy(),
                equipment.getUpdatedAt(),
                equipment.getUpdatedBy());
    }
}
