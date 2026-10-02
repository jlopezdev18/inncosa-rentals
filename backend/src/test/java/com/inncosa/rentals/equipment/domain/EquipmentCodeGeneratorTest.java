package com.inncosa.rentals.equipment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EquipmentCodeGeneratorTest {

    private final EquipmentCodeGenerator codeGenerator = new EquipmentCodeGenerator();

    @Test
    void formatUsesExpectedEquipmentCodePattern() {
        assertThat(codeGenerator.format(1)).isEqualTo("EQ-0001");
        assertThat(codeGenerator.format(12)).isEqualTo("EQ-0012");
        assertThat(codeGenerator.format(1234)).isEqualTo("EQ-1234");
    }
}
