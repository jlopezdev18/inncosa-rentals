package com.inncosa.rentals.availability.domain;

import com.inncosa.rentals.availability.dto.AvailabilityConflict;
import com.inncosa.rentals.shared.error.ConflictException;
import java.util.List;
import java.util.stream.Collectors;

public class AvailabilityConflictException extends ConflictException {
    private final List<AvailabilityConflict> conflicts;

    public AvailabilityConflictException(List<AvailabilityConflict> conflicts) {
        super(conflicts.stream().map(conflict -> "La máquina " + conflict.equipmentCode()
                + " está ocupada desde " + conflict.startDate()
                + (conflict.endDate() == null ? " hasta registrar devolución" : " hasta " + conflict.endDate()))
                .collect(Collectors.joining("; ")));
        this.conflicts = List.copyOf(conflicts);
    }

    public List<AvailabilityConflict> getConflicts() { return conflicts; }
}
