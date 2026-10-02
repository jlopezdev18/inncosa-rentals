package com.inncosa.rentals.equipment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class EquipmentTest {

    @Test
    void updateDetailsDoesNotChangeCode() {
        Equipment equipment = createEquipment();

        equipment.updateDetails(
                "Demoledor",
                "Demoledor electrico actualizado",
                "Bosch",
                "GSH",
                2024,
                "photos/demoledor.webp",
                Instant.parse("2026-09-15T10:00:00Z"),
                "system");

        assertThat(equipment.getCode()).isEqualTo("EQ-0001");
        assertThat(equipment.getName()).isEqualTo("Demoledor");
        assertThat(equipment.getDescription()).isEqualTo("Demoledor electrico actualizado");
    }

    @Test
    void markInactiveChangesStatusToInactive() {
        Equipment equipment = createEquipment();

        equipment.markInactive(Instant.parse("2026-09-15T10:00:00Z"), "system");

        assertThat(equipment.getStatus()).isEqualTo(EquipmentStatus.INACTIVE);
    }

    private Equipment createEquipment() {
        return Equipment.create(
                "EQ-0001",
                "Taladro",
                "Taladro percutor",
                null,
                null,
                null,
                null,
                Instant.parse("2026-09-15T09:00:00Z"),
                "system");
    }
}
