package com.inncosa.rentals.availability.service;

import com.inncosa.rentals.availability.domain.*;
import com.inncosa.rentals.availability.dto.*;
import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.equipment.repository.EquipmentRepository;
import com.inncosa.rentals.equipment.repository.MaintenancePeriodRepository;
import com.inncosa.rentals.equipment.service.EquipmentLockService;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import com.inncosa.rentals.rentals.repository.RentalItemRepository;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {
    private final EquipmentLockService locks;
    private final RentalItemRepository items;
    private final MaintenancePeriodRepository maintenance;
    private final EquipmentRepository equipment;
    private final Clock clock;
    private final ZoneId zone;

    public AvailabilityService(EquipmentLockService locks, RentalItemRepository items,
            MaintenancePeriodRepository maintenance, EquipmentRepository equipment, Clock clock,
            @Value("${app.time-zone:America/Tegucigalpa}") String zone) {
        this.locks = locks;
        this.items = items;
        this.maintenance = maintenance;
        this.equipment = equipment;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    /** Caller must persist its occupancy in the same transaction; locks survive this method. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<UUID, Equipment> requireAvailable(List<AvailabilityWindow> windows, UUID excludedMaintenanceId) {
        Map<UUID, Equipment> machines = locks.lockAll(windows.stream().map(AvailabilityWindow::equipmentId).toList());
        List<AvailabilityConflict> conflicts = conflicts(machines, windows, excludedMaintenanceId);
        if (!conflicts.isEmpty()) throw new AvailabilityConflictException(conflicts);
        return machines;
    }

    /**
     * Read-only preview of {@link #requireAvailable}: the same conflicts, without locking. It can go stale
     * at any moment, so writers must still call {@code requireAvailable}.
     */
    @Transactional(readOnly = true)
    public List<AvailabilityConflict> findConflicts(List<AvailabilityWindow> windows) {
        Map<UUID, Equipment> machines = new HashMap<>();
        equipment.findAllById(windows.stream().map(AvailabilityWindow::equipmentId).collect(Collectors.toSet()))
                .forEach(machine -> machines.put(machine.getId(), machine));
        for (AvailabilityWindow window : windows) {
            if (!machines.containsKey(window.equipmentId())) {
                throw new ResourceNotFoundException("La máquina " + window.equipmentId() + " no existe");
            }
        }
        return conflicts(machines, windows, null);
    }

    private List<AvailabilityConflict> conflicts(Map<UUID, Equipment> machines, List<AvailabilityWindow> windows,
            UUID excludedMaintenanceId) {
        List<AvailabilityConflict> conflicts = new ArrayList<>();
        LocalDate today = LocalDate.now(clock.withZone(zone));
        for (AvailabilityWindow window : windows) {
            Equipment machine = machines.get(window.equipmentId());
            DateInterval proposed = new DateInterval(window.startDate(), window.endDate());
            for (var item : items.findOccupancies(machine.getId(), window.startDate(), window.endDate(), today,
                    List.of(RentalStatus.RESERVED, RentalStatus.ACTIVE, RentalStatus.OVERDUE),
                    RentalStatus.ACTIVE, RentalStatus.OVERDUE)) {
                if (item.getId().equals(window.excludedRentalItemId())) continue;
                boolean open = item.getStatus() == RentalStatus.OVERDUE
                        || (item.getStatus() == RentalStatus.ACTIVE && item.getExpectedReturnDate().isBefore(today));
                LocalDate end = open ? null : item.getExpectedReturnDate();
                if (proposed.overlaps(new DateInterval(item.getStartDate(), end))) {
                    conflicts.add(new AvailabilityConflict(machine.getId(), machine.getCode(), "RENTAL",
                            item.getRentalId(), item.getId(), item.getStartDate(), end));
                }
            }
            for (var period : maintenance.findOccupancies(machine.getId(), window.startDate(), window.endDate())) {
                if (period.getId().equals(excludedMaintenanceId)) continue;
                conflicts.add(new AvailabilityConflict(machine.getId(), machine.getCode(), "MAINTENANCE",
                        period.getId(), null, period.getStartDate(), period.getEndDate()));
            }
        }
        return conflicts;
    }
}
