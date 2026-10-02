package com.inncosa.rentals.equipment.domain;

import org.springframework.stereotype.Component;

@Component
public class EquipmentCodeGenerator {

    public String format(long sequenceValue) {
        return "EQ-%04d".formatted(sequenceValue);
    }
}
